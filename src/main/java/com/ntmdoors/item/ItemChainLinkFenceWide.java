// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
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
 * Places a static wide chain-link fence in one click: the left anchor cell at the placement
 * position plus its right partner, both with the same horizontal facing toward the placing player.
 */
public class ItemChainLinkFenceWide extends ItemBlock {

    private final BlockChainLinkFenceWide fence;

    public ItemChainLinkFenceWide(BlockChainLinkFenceWide block) {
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
        BlockPos partnerPos = BlockChainLinkFenceWide.partnerPos(anchorPos, facing,
                BlockChainLinkFenceWide.Side.LEFT);

        if (world.isOutsideBuildHeight(anchorPos) || world.isOutsideBuildHeight(partnerPos)) {
            return EnumActionResult.FAIL;
        }
        if (!world.isBlockLoaded(anchorPos) || !world.isBlockLoaded(partnerPos)) {
            return EnumActionResult.FAIL;
        }
        if (!player.canPlayerEdit(anchorPos, side, stack)
                || !player.canPlayerEdit(partnerPos, side, stack)) {
            return EnumActionResult.FAIL;
        }
        if (!world.getBlockState(anchorPos).getBlock().isReplaceable(world, anchorPos)) {
            return EnumActionResult.FAIL;
        }
        if (!world.getBlockState(partnerPos).getBlock().isReplaceable(world, partnerPos)) {
            return EnumActionResult.FAIL;
        }

        if (world.isRemote) return EnumActionResult.SUCCESS;

        IBlockState anchor = fence.getDefaultState()
                .withProperty(BlockChainLinkFenceWide.FACING, facing)
                .withProperty(BlockChainLinkFenceWide.SIDE, BlockChainLinkFenceWide.Side.LEFT);
        world.setBlockState(anchorPos, anchor, 3);
        world.setBlockState(partnerPos, anchor.withProperty(
                BlockChainLinkFenceWide.SIDE, BlockChainLinkFenceWide.Side.RIGHT), 3);
        world.notifyNeighborsOfStateChange(anchorPos, fence, true);
        world.notifyNeighborsOfStateChange(partnerPos, fence, true);

        SoundType sound = fence.getSoundType(anchor, world, anchorPos, player);
        world.playSound(null, anchorPos, sound.getPlaceSound(), SoundCategory.BLOCKS,
                (sound.getVolume() + 1F) / 2F, sound.getPitch() * 0.8F);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
