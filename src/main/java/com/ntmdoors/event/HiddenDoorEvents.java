// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.event;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockDoorGeneric;
import com.ntmdoors.door.DoorDecls;
import com.ntmdoors.door.DoorState;
import com.ntmdoors.tile.TileEntityDoorGeneric;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemBlockSpecial;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

/**
 * Hidden Door camouflage interaction. Sneak + right-clicking the front face of a closed Hidden Door
 * with a block item assigns that block's texture to the clicked half (top or bottom cell) of the
 * front panel. The event runs before vanilla block placement so the held block is not consumed and
 * no block is placed against the door.
 */
@Mod.EventBusSubscriber(modid = NTMDoors.MODID)
public final class HiddenDoorEvents {

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled()) return;
        EntityPlayer player = event.getEntityPlayer();
        World world = event.getWorld();
        if (player == null || !player.isSneaking()) return;

        BlockPos pos = event.getPos();
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockDoorGeneric)) return;
        BlockDoorGeneric door = (BlockDoorGeneric) state.getBlock();
        if (door.decl != DoorDecls.HIDDEN_DOOR) return;
        EnumFacing facing = state.getValue(BlockDoorGeneric.FACING);
        if (event.getFace() != facing) return;

        TileEntityDoorGeneric core = door.getOwningCore(world, pos, state);
        if (core == null || core.getDecl() != DoorDecls.HIDDEN_DOOR) return;
        if (core.isBreached() || core.isThermiteFused() || core.getState() != DoorState.CLOSED) return;

        EnumHand hand = heldBlockHand(player);
        if (hand == null) return;
        ItemStack stack = player.getHeldItem(hand);
        Block block = blockFromItem(stack);
        if (block == null) return;

        if (!world.isRemote) {
            boolean top = pos.getY() > core.getPos().getY();
            core.setHiddenFrontBlock(top, block, stack.getMetadata());
        }

        event.setUseBlock(Event.Result.DENY);
        event.setUseItem(Event.Result.DENY);
        event.setCancellationResult(EnumActionResult.SUCCESS);
        event.setCanceled(true);
    }

    @Nullable
    private static EnumHand heldBlockHand(EntityPlayer player) {
        ItemStack main = player.getHeldItemMainhand();
        if (blockFromItem(main) != null) return EnumHand.MAIN_HAND;
        if (!main.isEmpty()) return null;
        ItemStack off = player.getHeldItemOffhand();
        return blockFromItem(off) != null ? EnumHand.OFF_HAND : null;
    }

    /** Block items include both ordinary ItemBlock subtypes and vanilla ItemBlockSpecial items. */
    @Nullable
    private static Block blockFromItem(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof ItemBlock) return ((ItemBlock) item).getBlock();
        if (item instanceof ItemBlockSpecial) return ((ItemBlockSpecial) item).getBlock();
        return null;
    }

    private HiddenDoorEvents() {
    }
}
