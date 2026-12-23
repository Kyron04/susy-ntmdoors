// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockChainLinkFence2x2;
import com.ntmdoors.block.BlockChainLinkFenceWide;

import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Places a static 2x2 chain-link fence panel in one click: the lower-left anchor cell at the
 * placement position plus its lower-right, upper-left and upper-right partners, all with the same
 * horizontal facing toward the placing player.
 */
public class ItemChainLinkFence2x2 extends ItemBlock {

    private final BlockChainLinkFence2x2 fence;

    public ItemChainLinkFence2x2(BlockChainLinkFence2x2 block) {
        super(block);
        this.fence = block;
        setCreativeTab(NTMDoors.TAB);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing side, float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        if (stack.isEmpty()) return EnumActionResult.FAIL;

        IBlockState clicked = world.getBlockState(pos);
        BlockPos anchorPos = clicked.getBlock().isReplaceable(world, pos) ? pos : pos.offset(side);
        EnumFacing facing = player.getHorizontalFacing().getOpposite();
        BlockPos lowerRight = BlockChainLinkFenceWide.partnerPos(anchorPos, facing,
                BlockChainLinkFenceWide.Side.LEFT);
        BlockPos upperLeft = anchorPos.up();
        BlockPos upperRight = lowerRight.up();
        BlockPos[] cells = {anchorPos, lowerRight, upperLeft, upperRight};

        for (BlockPos cell : cells) {
            if (world.isOutsideBuildHeight(cell) || !world.isBlockLoaded(cell)) {
                return EnumActionResult.FAIL;
            }
            if (!player.canPlayerEdit(cell, side, stack)) return EnumActionResult.FAIL;
            if (!world.getBlockState(cell).getBlock().isReplaceable(world, cell)) {
                return EnumActionResult.FAIL;
            }
        }

        if (world.isRemote) return EnumActionResult.SUCCESS;

        IBlockState lowerLeft = fence.getDefaultState()
                .withProperty(BlockChainLinkFence2x2.FACING, facing)
                .withProperty(BlockChainLinkFence2x2.CELL, BlockChainLinkFence2x2.Cell.LOWER_LEFT);
        // Set all four cells before notifying neighbours, so the orphan check never sees a
        // partially placed panel.
        world.setBlockState(anchorPos, lowerLeft, 2);
        world.setBlockState(lowerRight, lowerLeft.withProperty(
                BlockChainLinkFence2x2.CELL, BlockChainLinkFence2x2.Cell.LOWER_RIGHT), 2);
        world.setBlockState(upperLeft, lowerLeft.withProperty(
                BlockChainLinkFence2x2.CELL, BlockChainLinkFence2x2.Cell.UPPER_LEFT), 2);
        world.setBlockState(upperRight, lowerLeft.withProperty(
                BlockChainLinkFence2x2.CELL, BlockChainLinkFence2x2.Cell.UPPER_RIGHT), 2);
        for (BlockPos cell : cells) {
            world.notifyNeighborsOfStateChange(cell, fence, true);
        }

        SoundType sound = fence.getSoundType(lowerLeft, world, anchorPos, player);
        world.playSound(null, anchorPos, sound.getPlaceSound(), SoundCategory.BLOCKS,
                (sound.getVolume() + 1F) / 2F, sound.getPitch() * 0.8F);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
