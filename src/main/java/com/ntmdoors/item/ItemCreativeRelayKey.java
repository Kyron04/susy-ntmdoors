// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockEmancipationGrill;
import com.ntmdoors.tile.AssignedKeyDevice;
import com.ntmdoors.tile.TileEntityEmancipationGrill;
import com.ntmdoors.util.BiometricIds;
import com.ntmdoors.util.HeldItems;
import com.ntmdoors.util.InteractionGuard;
import com.ntmdoors.util.Names;
import com.ntmdoors.util.PrivateKeys;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Creative Relay Key. A debugging key that copies every assigned private key and biometric ID
 * from a security device onto itself, leaving the device untouched. The copied keys are stored in
 * the standard {@code PrivateKeys} list and the IDs in {@code BiometricIds}, so both are visible
 * in the keycard viewer (opened like a card with sneak + right-click) and in the item NBT.
 */
public class ItemCreativeRelayKey extends ItemRelayKey {

    public ItemCreativeRelayKey() {
        super("creative_relay_key");
        setMaxStackSize(1);
    }

    @Override
    protected TextFormatting nameColour() {
        return TextFormatting.LIGHT_PURPLE;
    }

    /** Sneak + right-click away from an interactive block opens the keycard viewer. */
    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!player.isSneaking() || InteractionGuard.targetsInteractiveBlock(player)) {
            return new ActionResult<>(EnumActionResult.PASS, stack);
        }
        if (world.isRemote) NTMDoors.proxy.openKeycardViewerGui(stack);
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos,
                                           EnumFacing side, float hitX, float hitY, float hitZ,
                                           EnumHand hand) {
        return useCreativeKey(player, world, pos, hand);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        return useCreativeKey(player, world, pos, hand);
    }

    /** Shared by the item hooks and the high-priority right-click event. */
    public static EnumActionResult useCreativeKey(EntityPlayer player, World world, BlockPos pos,
                                                  EnumHand hand) {
        if (player == null || world == null || pos == null || hand == null) {
            return EnumActionResult.PASS;
        }
        ItemStack held = player.getHeldItem(hand);
        if (!(held.getItem() instanceof ItemCreativeRelayKey)) return EnumActionResult.PASS;

        Target target = findTarget(world, pos);
        if (target == null) return EnumActionResult.PASS;
        // The client-only copy of a device may not carry its server-side keys; the server still
        // resolves the same block and does the actual copy.
        if (world.isRemote) return EnumActionResult.SUCCESS;

        boolean changed = false;
        for (PrivateKeys.Key key : target.device.getAssignedKeys()) {
            if (PrivateKeys.add(held, key.name, key.serial)) changed = true;
        }
        for (BiometricIds.Entry id : target.device.getAssignedBiometricIds()) {
            if (BiometricIds.add(held, id.uuid, id.name)) changed = true;
        }
        if (changed) HeldItems.sync(player);
        return EnumActionResult.SUCCESS;
    }

    @Nullable
    private static Target findTarget(World world, BlockPos clicked) {
        if (world == null || clicked == null || !world.isBlockLoaded(clicked)) return null;
        BlockPos core = clicked;
        IBlockState state = world.getBlockState(clicked);
        if (state.getBlock() instanceof BlockEmancipationGrill) {
            core = ((BlockEmancipationGrill) state.getBlock()).corePos(clicked, state);
            if (core == null || !world.isBlockLoaded(core)) return null;
        }
        TileEntity te = world.getTileEntity(core);
        if (te instanceof TileEntityEmancipationGrill) {
            te = ((TileEntityEmancipationGrill) te).getSecurityCore();
        }
        if (!(te instanceof AssignedKeyDevice)) return null;
        return new Target((AssignedKeyDevice) te);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        Names.addDescription(tooltip,
                "Right Click any security device with assigned keys to acquire keys");
    }

    private static final class Target {

        final AssignedKeyDevice device;

        Target(AssignedKeyDevice device) {
            this.device = device;
        }
    }
}
