// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.world;

import com.ntmdoors.NTMDoors;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemFlintAndSteel;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Keeps normal building inside the five-by-five-chunk plot the player is currently in. Visitors
 * are allowed to build just like the owner for now; the owner/visitor permission split is a
 * later feature.
 *
 * <p>Fire and fluids are rejected anywhere in the void. Block placement of fire or a liquid is
 * cancelled; fluid placement and source creation events are cancelled; any fire/fluid block that
 * still appears is removed on its neighbour update; and bucket/flint/fire-charge/fluid-container
 * use is cancelled before it can place anything. Dispensers and droppers in the void have
 * fire/fluid-capable items voided. Fire spread is additionally disabled in
 * {@link StasisWorldEvents}.</p>
 */
@Mod.EventBusSubscriber(modid = NTMDoors.MODID)
public final class StasisBuildGuard {

    private StasisBuildGuard() {
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.PlaceEvent event) {
        if (event.getWorld().provider.getDimension() == ModDimensions.STASIS_ID) {
            IBlockState placed = event.getPlacedBlock();
            if (placed.getBlock() == Blocks.FIRE || placed.getMaterial().isLiquid()) {
                event.setCanceled(true);
                return;
            }
        }
        guard(event, event.getPlayer());
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        guard(event, event.getPlayer());
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (isForbiddenItem(event.getEntityPlayer(), event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isForbiddenItem(event.getEntityPlayer(), event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    /** Catches fluid flow and source creation from buckets, dispensers and modded handlers. */
    @SubscribeEvent
    public static void onFluidPlace(BlockEvent.FluidPlaceBlockEvent event) {
        if (event.getWorld().provider.getDimension() != ModDimensions.STASIS_ID) return;
        event.setNewState(Blocks.AIR.getDefaultState());
        if (event.isCancelable()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onCreateFluidSource(BlockEvent.CreateFluidSourceEvent event) {
        if (event.getWorld().provider.getDimension() != ModDimensions.STASIS_ID) return;
        if (event.isCancelable()) event.setCanceled(true);
    }

    /** Last-resort cleanup for fire/fluids placed by a source that bypassed the item guards. */
    @SubscribeEvent
    public static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (event.getWorld().provider.getDimension() != ModDimensions.STASIS_ID) return;
        BlockPos pos = event.getPos();
        IBlockState state = event.getWorld().getBlockState(pos);
        if (state.getBlock() == Blocks.FIRE || state.getMaterial().isLiquid()) {
            event.getWorld().setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        }
    }

    /** Voids fire/fluid-capable items from loaded dispensers and droppers in the void. */
    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote) return;
        if (event.world.provider.getDimension() != ModDimensions.STASIS_ID) return;
        if (event.world.getTotalWorldTime() % 20L != 0L) return;

        for (TileEntity tile : event.world.loadedTileEntityList) {
            if (!(tile instanceof TileEntityDispenser)) continue;
            TileEntityDispenser dispenser = (TileEntityDispenser) tile;
            boolean changed = false;
            for (int slot = 0; slot < dispenser.getSizeInventory(); slot++) {
                if (isForbiddenStack(dispenser.getStackInSlot(slot))) {
                    dispenser.setInventorySlotContents(slot, ItemStack.EMPTY);
                    changed = true;
                }
            }
            if (changed) dispenser.markDirty();
        }
    }

    private static boolean isForbiddenItem(EntityPlayer player, ItemStack stack) {
        if (player == null || player.world.provider.getDimension() != ModDimensions.STASIS_ID) {
            return false;
        }
        return isForbiddenStack(stack);
    }

    private static boolean isForbiddenStack(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        if (item instanceof ItemBucket || item instanceof ItemFlintAndSteel) return true;
        if (item == Items.FIRE_CHARGE) return true;
        return FluidUtil.getFluidHandler(stack) != null;
    }

    private static void guard(BlockEvent event, EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP)) return;
        if (event.getWorld().provider.getDimension() != ModDimensions.STASIS_ID) return;
        StasisPlot plot = StasisPlots.currentPlot((EntityPlayerMP) player);
        if (plot == null) return;
        BlockPos pos = event.getPos();
        if (!plot.containsChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
            event.setCanceled(true);
        }
    }
}
