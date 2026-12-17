// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.block.BlockEmancipationGrill;
import com.ntmdoors.network.MessageExtractionLoop;
import com.ntmdoors.network.ModNetwork;
import com.ntmdoors.tile.AssignedKeyDevice;
import com.ntmdoors.util.ExtractionKeyData;
import com.ntmdoors.util.HeldItems;
import com.ntmdoors.util.ModSounds;
import com.ntmdoors.util.Names;
import com.ntmdoors.util.PrivateKeys;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Extraction Relay Key. Sneak right-clicking a device that has assigned private keys removes this
 * key from the inventory, starts a 30-second extraction and returns it with a copy of the device's
 * private-key NBT when the timer finishes. The player must stay within six blocks of the device
 * throughout; leaving the range, losing the device or dying cancels the job and returns the key
 * unchanged. It is a Relay Key subclass so the extracted keys can be used by the Keycard
 * Programmer and stored in the Keycard Holder, but it is deliberately absent from the Undefined
 * Relay Key picker and cannot generate a key of its own.
 */
public class ItemExtractionRelayKey extends ItemRelayKey {

    private static final float SOUND_VOLUME = 0.8F;
    private static final double LOOP_AUDIO_RANGE = 32.0D;

    public ItemExtractionRelayKey() {
        super("extraction_relay_key");
        setMaxStackSize(1);
    }

    @Override
    protected TextFormatting nameColour() {
        return TextFormatting.DARK_PURPLE;
    }

    /** This key only receives keys from a device, never from the blank-key naming screen. */
    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        return new ActionResult<>(EnumActionResult.PASS, player.getHeldItem(hand));
    }

    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos,
                                           EnumFacing side, float hitX, float hitY, float hitZ,
                                           EnumHand hand) {
        if (!player.isSneaking()) return EnumActionResult.PASS;
        return useExtractionKey(player, world, pos, hand);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!player.isSneaking()) return EnumActionResult.PASS;
        return useExtractionKey(player, world, pos, hand);
    }

    /** Shared by the item hooks and the high-priority right-click event. */
    public static EnumActionResult useExtractionKey(EntityPlayer player, World world, BlockPos pos,
                                                     EnumHand hand) {
        if (player == null || world == null || pos == null || hand == null
                || !player.isSneaking()) {
            return EnumActionResult.PASS;
        }
        ItemStack held = player.getHeldItem(hand);
        if (!(held.getItem() instanceof ItemExtractionRelayKey)) return EnumActionResult.PASS;

        Target target = findTarget(world, pos);
        if (target == null) return EnumActionResult.PASS;
        if (world.isRemote) return EnumActionResult.SUCCESS;

        if (ExtractionKeyData.get(player) != null) {
            player.sendStatusMessage(new TextComponentTranslation("ntmdoors.msg.extraction_busy"),
                    true);
            return EnumActionResult.SUCCESS;
        }

        List<PrivateKeys.Key> keys = new ArrayList<>(target.device.getAssignedKeys());
        if (keys.isEmpty()) {
            player.sendStatusMessage(new TextComponentTranslation("ntmdoors.msg.extraction_empty"),
                    true);
            return EnumActionResult.SUCCESS;
        }
        if (!withinRange(player, pos)) {
            player.sendStatusMessage(new TextComponentTranslation(
                    "ntmdoors.msg.extraction_out_of_range"), true);
            return EnumActionResult.SUCCESS;
        }

        ItemStack key = held.copy();
        key.setCount(1);
        if (held.getCount() <= 1) {
            player.setHeldItem(hand, ItemStack.EMPTY);
        } else {
            held.shrink(1);
        }
        ExtractionKeyData.start(player, world.provider.getDimension(), target.core,
                pos.toImmutable(), key, keys);
        HeldItems.sync(player);
        world.playSound(null, pos, ModSounds.BUTTON9, SoundCategory.BLOCKS, SOUND_VOLUME, 1F);
        broadcastLoop(world, true, pos, player.getUniqueID(), null);
        player.sendStatusMessage(new TextComponentTranslation("ntmdoors.msg.extraction_progress",
                ExtractionKeyData.DURATION_TICKS / 20), true);
        return EnumActionResult.SUCCESS;
    }

    /** Server side: advances one active extraction by a tick. */
    public static void tickExtraction(EntityPlayer player) {
        if (player == null || player.world == null || player.world.isRemote) return;
        ExtractionKeyData.Session session = ExtractionKeyData.get(player);
        if (session == null) return;

        if (player.isDead) {
            cancelExtraction(player, null);
            return;
        }
        World world = player.world;
        if (world.provider.getDimension() != session.dimension
                || !withinRange(player, session.anchor)) {
            cancelExtraction(player, "ntmdoors.msg.extraction_out_of_range");
            return;
        }
        if (!isValidTarget(world, session.core)) {
            cancelExtraction(player, "ntmdoors.msg.extraction_device_lost");
            return;
        }

        session.ticksRemaining--;
        if (session.ticksRemaining <= 0) {
            ExtractionKeyData.clear(player);
            broadcastLoop(world, false, session.anchor, player.getUniqueID(), player);
            world.playSound(null, session.anchor, ModSounds.SCANNER_BUTTON3, SoundCategory.BLOCKS,
                    SOUND_VOLUME, 1F);
            ItemStack key = session.key.copy();
            for (PrivateKeys.Key extracted : session.extractedKeys) {
                PrivateKeys.add(key, extracted.name, extracted.serial);
            }
            giveKey(player, key, true);
            player.sendStatusMessage(new TextComponentTranslation(
                    "ntmdoors.msg.extraction_complete"), true);
            return;
        }

        ExtractionKeyData.setTicks(player, session.ticksRemaining);
        if (session.ticksRemaining % 20 == 0) {
            player.sendStatusMessage(new TextComponentTranslation("ntmdoors.msg.extraction_progress",
                    session.ticksRemaining / 20), true);
        }
    }

    /** Server side: stops the active job, if any, and returns the held key unchanged. */
    public static void cancelExtraction(EntityPlayer player, @Nullable String messageKey) {
        cancel(player, messageKey, true);
    }

    /** Server side: a logout is about to save the player, so return the key without networking. */
    public static void cancelOnLogout(EntityPlayer player) {
        cancel(player, null, false);
    }

    private static void cancel(EntityPlayer player, @Nullable String messageKey, boolean sync) {
        if (player == null || player.world == null || player.world.isRemote) return;
        ExtractionKeyData.Session session = ExtractionKeyData.get(player);
        if (session == null) return;
        ExtractionKeyData.clear(player);
        broadcastLoop(player.world, false, session.anchor, player.getUniqueID(), player);
        if (messageKey != null) {
            player.world.playSound(null, session.anchor, ModSounds.SCANNER_BUTTON8,
                    SoundCategory.BLOCKS, SOUND_VOLUME, 1F);
        }
        giveKey(player, session.key.copy(), sync);
        if (messageKey != null) {
            player.sendStatusMessage(new TextComponentTranslation(messageKey), true);
        }
    }

    private static void broadcastLoop(World world, boolean start, BlockPos pos, UUID owner,
                                      @Nullable EntityPlayer direct) {
        if (world == null || world.isRemote || pos == null || owner == null) return;
        MessageExtractionLoop message = new MessageExtractionLoop(start, owner, pos);
        ModNetwork.INSTANCE.sendToAllAround(message, new NetworkRegistry.TargetPoint(
                world.provider.getDimension(), pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D, LOOP_AUDIO_RANGE));
        if (!start && direct instanceof EntityPlayerMP) {
            ModNetwork.INSTANCE.sendTo(message, (EntityPlayerMP) direct);
        }
    }

    private static void giveKey(EntityPlayer player, ItemStack key, boolean sync) {
        if (key.isEmpty()) return;
        if (!player.inventory.addItemStackToInventory(key) && !key.isEmpty()) {
            player.dropItem(key, false);
        }
        if (sync) {
            HeldItems.sync(player);
        } else {
            player.inventory.markDirty();
        }
    }

    private static boolean withinRange(EntityPlayer player, BlockPos pos) {
        double dx = player.posX - (pos.getX() + 0.5D);
        double dy = player.posY - (pos.getY() + 0.5D);
        double dz = player.posZ - (pos.getZ() + 0.5D);
        return dx * dx + dy * dy + dz * dz <= ExtractionKeyData.RANGE * ExtractionKeyData.RANGE;
    }

    private static boolean isValidTarget(World world, BlockPos core) {
        return world != null && core != null && world.isBlockLoaded(core)
                && world.getTileEntity(core) instanceof AssignedKeyDevice;
    }

    @Nullable
    private static Target findTarget(World world, BlockPos clicked) {
        if (world == null || clicked == null || !world.isBlockLoaded(clicked)) return null;
        BlockPos core = clicked;
        IBlockState state = world.getBlockState(clicked);
        if (state.getBlock() instanceof BlockEmancipationGrill) {
            core = ((BlockEmancipationGrill) state.getBlock()).corePos(clicked, state);
            if (!world.isBlockLoaded(core)) return null;
        }
        TileEntity te = world.getTileEntity(core);
        if (!(te instanceof AssignedKeyDevice)) return null;
        return new Target(core.toImmutable(), (AssignedKeyDevice) te);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        Names.addDescription(tooltip,
                "Extracts the private key data of devices",
                "with assigned keys. Will not work on",
                "empty devices.");
        PrivateKeys.addTooltip(tooltip, stack);
    }

    private static final class Target {

        final BlockPos core;
        final AssignedKeyDevice device;

        Target(BlockPos core, AssignedKeyDevice device) {
            this.core = core;
            this.device = device;
        }
    }
}
