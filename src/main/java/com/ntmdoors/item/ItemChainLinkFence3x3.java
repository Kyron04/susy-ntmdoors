// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockChainLinkFence3x3;
import com.ntmdoors.tile.TileEntityChainLinkFencePart;

import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Places a static 3-tall chain-link fence piece in one click. 3 by 3 panels place a 3-column by
 * 3-row block of cells with the CORE at the lower-left; 3 by 3 corners and 3 by 1 panels place a
 * 3-cell column with the CORE at the bottom. Every cell faces toward the placing player.
 */
public class ItemChainLinkFence3x3 extends ItemBlock {

    private final BlockChainLinkFence3x3 fence;

    public ItemChainLinkFence3x3(BlockChainLinkFence3x3 block) {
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
        BlockPos corePos = clicked.getBlock().isReplaceable(world, pos) ? pos : pos.offset(side);
        EnumFacing facing = player.getHorizontalFacing().getOpposite();
        BlockPos[] cells = BlockChainLinkFence3x3.allCells(corePos, facing, fence.kind());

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

        IBlockState dummy = fence.getDefaultState()
                .withProperty(BlockChainLinkFence3x3.FACING, facing)
                .withProperty(BlockChainLinkFence3x3.PART, BlockChainLinkFence3x3.Part.DUMMY);
        IBlockState core = fence.getDefaultState()
                .withProperty(BlockChainLinkFence3x3.FACING, facing)
                .withProperty(BlockChainLinkFence3x3.PART, BlockChainLinkFence3x3.Part.CORE);
        for (int i = 1; i < cells.length; i++) {
            world.setBlockState(cells[i], dummy, 2);
        }
        world.setBlockState(corePos, core, 2);
        for (int i = 1; i < cells.length; i++) {
            TileEntity te = world.getTileEntity(cells[i]);
            if (te instanceof TileEntityChainLinkFencePart) {
                ((TileEntityChainLinkFencePart) te).setCorePos(corePos);
            }
        }
        for (BlockPos cell : cells) {
            world.notifyNeighborsOfStateChange(cell, fence, true);
        }

        SoundType sound = fence.getSoundType(core, world, corePos, player);
        world.playSound(null, corePos, sound.getPlaceSound(), SoundCategory.BLOCKS,
                (sound.getVolume() + 1F) / 2F, sound.getPitch() * 0.8F);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
