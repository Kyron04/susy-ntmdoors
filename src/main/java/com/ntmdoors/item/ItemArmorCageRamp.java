// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockArmorCageRamp;
import com.ntmdoors.door.DoorPlacementGuard;
import com.ntmdoors.tile.TileEntityArmorCagePart;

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
 * Places the whole 1x2x2 armor cage ramp in one click. The CORE is the bottom-back cell and the
 * second cell extends toward the placing player, so the ramp faces the player and its top lip
 * sits at the back edge of the core cell.
 */
public class ItemArmorCageRamp extends ItemBlock {

    private final BlockArmorCageRamp ramp;

    public ItemArmorCageRamp(BlockArmorCageRamp ramp) {
        super(ramp);
        this.ramp = ramp;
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
        BlockPos[] cells = BlockArmorCageRamp.allCells(corePos, facing);

        for (BlockPos cell : cells) {
            if (world.isOutsideBuildHeight(cell) || !world.isBlockLoaded(cell)) {
                return EnumActionResult.FAIL;
            }
            if (!player.canPlayerEdit(cell, side, stack)) return EnumActionResult.FAIL;
            if (DoorPlacementGuard.blocksPlacement(world, cell)) return EnumActionResult.FAIL;
            if (!world.getBlockState(cell).getBlock().isReplaceable(world, cell)) {
                return EnumActionResult.FAIL;
            }
        }

        if (world.isRemote) return EnumActionResult.SUCCESS;

        IBlockState dummy = ramp.getDefaultState()
                .withProperty(BlockArmorCageRamp.FACING, facing)
                .withProperty(BlockArmorCageRamp.PART, BlockArmorCageRamp.Part.DUMMY);
        IBlockState core = ramp.getDefaultState()
                .withProperty(BlockArmorCageRamp.FACING, facing)
                .withProperty(BlockArmorCageRamp.PART, BlockArmorCageRamp.Part.CORE);
        for (int i = 1; i < cells.length; i++) {
            world.setBlockState(cells[i], dummy, 2);
        }
        world.setBlockState(corePos, core, 2);
        for (int i = 1; i < cells.length; i++) {
            TileEntity te = world.getTileEntity(cells[i]);
            if (te instanceof TileEntityArmorCagePart) {
                ((TileEntityArmorCagePart) te).setCorePos(corePos);
            }
            world.notifyBlockUpdate(cells[i], dummy, dummy, 3);
        }
        for (BlockPos cell : cells) {
            world.notifyNeighborsOfStateChange(cell, ramp, true);
        }

        SoundType sound = ramp.getSoundType(core, world, corePos, player);
        world.playSound(null, corePos, sound.getPlaceSound(), SoundCategory.BLOCKS,
                (sound.getVolume() + 1F) / 2F, sound.getPitch() * 0.8F);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
