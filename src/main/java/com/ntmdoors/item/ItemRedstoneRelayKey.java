// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockArmorCage;
import com.ntmdoors.block.BlockDoorGeneric;
import com.ntmdoors.block.BlockEmancipationGrill;
import com.ntmdoors.tile.RedstoneBinding;
import com.ntmdoors.tile.TileEntityArmorCage;
import com.ntmdoors.tile.TileEntityCompactCognitiveDampener;
import com.ntmdoors.tile.TileEntityDoorGeneric;
import com.ntmdoors.tile.TileEntityDoorKeypad;
import com.ntmdoors.tile.TileEntityEmancipationGrill;
import com.ntmdoors.tile.TileEntityKeycardScanner;
import com.ntmdoors.tile.TileEntityMotionSensor;
import com.ntmdoors.tile.TileEntityRedstoneGate;
import com.ntmdoors.tile.TileEntitySafe;
import com.ntmdoors.tile.TileEntitySpeaker;
import com.ntmdoors.util.HeldItems;
import com.ntmdoors.util.Names;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Redstone Relay Key. Sneak right-click a safe or scanner (or normal-click a speaker) to start or
 * finish a wireless binding session, then sneak right-click a gate or target to link it. A session
 * started on a gate links other gates, doors, armor cages, grills and speakers to that gate's
 * output; a session started on a Motion Sensor can drive doors, grills, speakers and gates
 * directly.
 */
public class ItemRedstoneRelayKey extends Item {

    public ItemRedstoneRelayKey() {
        setRegistryName(NTMDoors.MODID, "redstone_relay_key");
        setTranslationKey(NTMDoors.MODID + ".redstone_relay_key");
        setCreativeTab(NTMDoors.TAB);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return TextFormatting.RED + super.getItemStackDisplayName(stack);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        TileEntity te = world.getTileEntity(pos);

        // The speaker uses a normal click for its own binding session because shift-right-click is
        // its GUI gesture. A gate/sensor session links it on sneak + right-click instead.
        if (!player.isSneaking()) {
            if (te instanceof TileEntitySpeaker) {
                if (!world.isRemote) {
                    ((TileEntitySpeaker) te).getRedstoneBinding().toggle(player);
                }
                return EnumActionResult.SUCCESS;
            }
            return EnumActionResult.PASS;
        }

        if (world.isRemote) {
            // Sneak-clicking a keypad opens its security-code screen, then the configuration GUI.
            // Gate binding uses a normal click on the keypad, handled by BlockDoorKeypad.
            if (te instanceof TileEntityDoorKeypad) {
                TileEntityDoorKeypad keypad = (TileEntityDoorKeypad) te;
                if (keypad.hasOwner() && !keypad.isOwnedBy(player)) {
                    player.sendStatusMessage(new TextComponentTranslation(
                            "ntmdoors.msg.keypad_owner_only"), true);
                } else {
                    NTMDoors.proxy.openKeypadSecurityCodeGui(pos);
                }
            }
            return EnumActionResult.SUCCESS;
        }

        RedstoneBinding binding = RedstoneBinding.findSession(world, player);

        TileEntityEmancipationGrill grill = findGrill(world, pos);
        if (grill != null) {
            if (binding != null && binding.canDriveDevices()) {
                binding.linkGrill(player, grill);
            } else {
                TileEntityEmancipationGrill core = grill.getSecurityCore();
                if (core.getOwnerId() != null && !core.isOwnedBy(player)) {
                    player.sendStatusMessage(new TextComponentTranslation(
                            "ntmdoors.msg.redstone_grill_bind_owner_only"), true);
                    return EnumActionResult.SUCCESS;
                }
                grill.getRedstoneBinding().toggle(player);
            }
            return EnumActionResult.SUCCESS;
        }

        if (te instanceof TileEntitySafe) {
            ((TileEntitySafe) te).getRedstoneBinding().toggle(player);
        } else if (te instanceof TileEntityKeycardScanner) {
            ((TileEntityKeycardScanner) te).getRedstoneBinding().toggle(player);
        } else if (te instanceof TileEntitySpeaker) {
            TileEntitySpeaker speaker = (TileEntitySpeaker) te;
            if (binding != null && binding.canDriveDevices()) {
                binding.linkSpeaker(player, speaker);
            } else {
                speaker.getRedstoneBinding().toggle(player);
            }
        } else if (te instanceof TileEntityMotionSensor) {
            ((TileEntityMotionSensor) te).getRedstoneBinding().toggle(player);
        } else if (te instanceof TileEntityCompactCognitiveDampener) {
            if (binding == null || !binding.isGateHost()) {
                player.sendStatusMessage(new TextComponentTranslation(
                        "ntmdoors.msg.redstone_dampener_gate_only"), true);
            } else {
                binding.linkDampener(player, (TileEntityCompactCognitiveDampener) te);
            }
        } else if (te instanceof TileEntityRedstoneGate) {
            TileEntityRedstoneGate gate = (TileEntityRedstoneGate) te;
            if (binding == null) {
                // Starting here turns the gate into a relay for other gates and doors.
                gate.getRedstoneBinding().toggle(player);
            } else if (binding.isHost(gate)) {
                binding.stop(player);
            } else {
                binding.link(player, gate);
            }
        } else if (world.getBlockState(pos).getBlock() instanceof BlockArmorCage) {
            TileEntityArmorCage cage = findCage(world, pos);
            if (cage != null) {
                if (binding == null) {
                    player.sendStatusMessage(new TextComponentTranslation(
                            "ntmdoors.msg.redstone_binding_required"), true);
                } else {
                    binding.linkCage(player, cage);
                }
            }
        } else {
            TileEntityDoorGeneric door = findDoor(world, pos);
            if (door != null) {
                if (binding == null) {
                    player.sendStatusMessage(new TextComponentTranslation(
                            "ntmdoors.msg.redstone_binding_required"), true);
                } else if (!binding.canDriveDevices()) {
                    player.sendStatusMessage(new TextComponentTranslation(
                            "ntmdoors.msg.redstone_door_gate_only"), true);
                } else {
                    binding.linkDoor(player, door);
                }
            }
        }
        return EnumActionResult.SUCCESS;
    }

    @Nullable
    private static TileEntityDoorGeneric findDoor(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockDoorGeneric)) return null;
        return ((BlockDoorGeneric) state.getBlock()).getCore(world, pos, state);
    }

    @Nullable
    private static TileEntityArmorCage findCage(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockArmorCage)) return null;
        return ((BlockArmorCage) state.getBlock()).getCoreTile(world, pos, state);
    }

    @Nullable
    private static TileEntityEmancipationGrill findGrill(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockEmancipationGrill)) return null;
        BlockEmancipationGrill grill = (BlockEmancipationGrill) state.getBlock();
        BlockPos corePos = grill.corePos(pos, state);
        TileEntity te = world.getTileEntity(corePos);
        return te instanceof TileEntityEmancipationGrill ? (TileEntityEmancipationGrill) te : null;
    }

    /** True when either hand holds a Redstone Relay Key. */
    public static boolean isHeldBy(EntityPlayer player) {
        return HeldItems.holds(player, ItemRedstoneRelayKey.class);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        Names.addDescription(tooltip,
                "Links keypads, scanners, safes, speakers,",
                "sensors and compact dampeners to a Redstone Gate.",
                "Sneak + Right Click a gate to bind",
                "gates, doors, armor cages, grills and speakers.",
                "Sensors can bind doors, grills and speakers directly.",
                "Each successful link ends the session.",
                "Normal Right Click a Speaker to bind it.",
                "Sneak + Right Click a Keypad to configure it.",
                "Sneak + Right Click a Motion Sensor to bind it.",
                "Start on a Redstone Gate, then sneak + right",
                "click a compact dampener with Redstone Activities on.",
                "Sneak + Right Click a Grill to bind it.");
    }
}
