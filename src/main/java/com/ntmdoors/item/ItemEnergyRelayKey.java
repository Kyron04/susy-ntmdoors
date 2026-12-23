// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockEnergyGate;
import com.ntmdoors.config.EnergyConfig;
import com.ntmdoors.energy.EnergyDevice;
import com.ntmdoors.energy.EnergyDevices;
import com.ntmdoors.tile.TileEntityEnergyGate;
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
 * Energy Relay Key. Sneak + right-click an Energy Gate to start or end a binding session. While
 * the session is active, sneak + right-click eligible devices to toggle their link to that gate;
 * existing links are already present, so linked devices can be clicked off. Sneaking on a linked
 * device outside a session removes its single loaded gate link directly. Any player may link or
 * unlink devices, matching the redstone key.
 */
public class ItemEnergyRelayKey extends Item {

    private static final double REACH_SQUARED = 64.0D;

    public ItemEnergyRelayKey() {
        setRegistryName(NTMDoors.MODID, "energy_relay_key");
        setTranslationKey(NTMDoors.MODID + ".energy_relay_key");
        setCreativeTab(NTMDoors.TAB);
        setMaxStackSize(1);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return TextFormatting.BLUE + super.getItemStackDisplayName(stack);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!player.isSneaking()) return EnumActionResult.PASS;

        IBlockState state = world.getBlockState(pos);
        boolean energyGate = state.getBlock() instanceof BlockEnergyGate;
        if (world.isRemote) {
            if (energyGate || EnergyDevices.findCore(world, pos) != null) {
                return EnumActionResult.SUCCESS;
            }
            return EnumActionResult.PASS;
        }

        if (!withinReach(player, pos)) {
            player.sendStatusMessage(new TextComponentTranslation(
                    "ntmdoors.msg.energy_link_out_of_reach"), true);
            return EnumActionResult.SUCCESS;
        }
        if (!EnergyConfig.enabled()) {
            player.sendStatusMessage(new TextComponentTranslation(
                    "ntmdoors.msg.energy_disabled"), true);
            return EnumActionResult.SUCCESS;
        }

        if (energyGate) {
            TileEntityEnergyGate gate = BlockEnergyGate.ensureTileEntity(world, pos, state);
            if (gate != null) gate.toggleBinding(player);
            return EnumActionResult.SUCCESS;
        }

        TileEntity device = EnergyDevices.findCore(world, pos);
        if (device == null) return EnumActionResult.PASS;

        TileEntityEnergyGate session = TileEntityEnergyGate.findSession(world, player);
        if (session != null) {
            session.toggleDevice(player, device);
            return EnumActionResult.SUCCESS;
        }

        if (!(device instanceof EnergyDevice)) {
            player.sendStatusMessage(new TextComponentTranslation(
                    "ntmdoors.msg.energy_device_invalid"), true);
            return EnumActionResult.SUCCESS;
        }
        List<TileEntityEnergyGate> linkedGates =
                TileEntityEnergyGate.findLinkedGates(world, device.getPos());
        if (linkedGates.size() == 1) {
            linkedGates.get(0).unlinkDevice(player, device.getPos());
        } else if (linkedGates.size() > 1) {
            player.sendStatusMessage(new TextComponentTranslation(
                    "ntmdoors.msg.energy_multiple_gates"), true);
        } else {
            player.sendStatusMessage(new TextComponentTranslation(
                    "ntmdoors.msg.energy_binding_required"), true);
        }
        return EnumActionResult.SUCCESS;
    }

    private static boolean withinReach(EntityPlayer player, BlockPos pos) {
        return player.getDistanceSq(pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D) <= REACH_SQUARED;
    }

    /** True when either hand holds an Energy Relay Key. */
    public static boolean isHeldBy(EntityPlayer player) {
        return HeldItems.holds(player, ItemEnergyRelayKey.class);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        Names.addDescription(tooltip,
                "Links powered devices to an Energy Gate.",
                "Sneak + Right Click an Energy Gate to start",
                "or end a link session.",
                "Sneak + Right Click a Grill, Compact",
                "Cognitive Dampener or Armor Cage to toggle",
                "its link while a session is active.",
                "Sneak + Right Click a linked device outside",
                "a session to remove its link directly.",
                "Only same-dimension devices within range can",
                "be linked; gates cannot link to other gates.");
    }
}
