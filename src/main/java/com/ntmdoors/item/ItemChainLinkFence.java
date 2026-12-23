// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockChainLinkFence;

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
 * Places a static 1x2 chain-link fence column in one click: the lower cell plus its upper partner,
 * both with the same horizontal facing toward the placing player.
 */
public class ItemChainLinkFence extends ItemBlock {

    private final BlockChainLinkFence fence;

    public ItemChainLinkFence(BlockChainLinkFence block) {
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
        BlockPos lowerPos = clicked.getBlock().isReplaceable(world, pos) ? pos : pos.offset(side);
        BlockPos upperPos = lowerPos.up();

        if (world.isOutsideBuildHeight(lowerPos) || world.isOutsideBuildHeight(upperPos)) {
            return EnumActionResult.FAIL;
        }
        if (!world.isBlockLoaded(lowerPos) || !world.isBlockLoaded(upperPos)) return EnumActionResult.FAIL;
        if (!player.canPlayerEdit(lowerPos, side, stack)
                || !player.canPlayerEdit(upperPos, side, stack)) {
            return EnumActionResult.FAIL;
        }
        if (!world.getBlockState(lowerPos).getBlock().isReplaceable(world, lowerPos)) {
            return EnumActionResult.FAIL;
        }
        if (!world.getBlockState(upperPos).getBlock().isReplaceable(world, upperPos)) {
            return EnumActionResult.FAIL;
        }

        if (world.isRemote) return EnumActionResult.SUCCESS;

        EnumFacing facing = player.getHorizontalFacing().getOpposite();
        IBlockState lower = fence.getDefaultState()
                .withProperty(BlockChainLinkFence.FACING, facing)
                .withProperty(BlockChainLinkFence.HALF, BlockChainLinkFence.Half.LOWER);
        world.setBlockState(lowerPos, lower, 3);
        world.setBlockState(upperPos,
                lower.withProperty(BlockChainLinkFence.HALF, BlockChainLinkFence.Half.UPPER), 3);
        world.notifyNeighborsOfStateChange(lowerPos, fence, true);
        world.notifyNeighborsOfStateChange(upperPos, fence, true);

        SoundType sound = fence.getSoundType(lower, world, lowerPos, player);
        world.playSound(null, lowerPos, sound.getPlaceSound(), SoundCategory.BLOCKS,
                (sound.getVolume() + 1F) / 2F, sound.getPitch() * 0.8F);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
