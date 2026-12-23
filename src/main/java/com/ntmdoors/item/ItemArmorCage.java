// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockArmorCage;
import com.ntmdoors.door.DoorPlacementGuard;
import com.ntmdoors.tile.TileEntityArmorCage;
import com.ntmdoors.tile.TileEntityArmorCagePart;
import com.ntmdoors.util.Names;

import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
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
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Places a whole armor cage in one click. The CORE is the bottom-centre cell, so the model is
 * centred on the clicked cell and faces the placing player. The placing player is recorded as the
 * cage's owner.
 */
public class ItemArmorCage extends ItemBlock {

    private static final String TOOLTIP_KEY =
            "tile." + NTMDoors.MODID + "." + BlockArmorCage.REGISTRY_NAME + ".tooltip";
    private static final String TOOLTIP_FALLBACK =
            "Secure your armor in a glorified armor stand inspired by the BMRF";

    private final BlockArmorCage cage;

    public ItemArmorCage(BlockArmorCage cage) {
        super(cage);
        this.cage = cage;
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
        BlockPos[] cells = cage.cellsFor(corePos, facing);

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

        IBlockState dummy = cage.getDefaultState()
                .withProperty(BlockArmorCage.FACING, facing)
                .withProperty(BlockArmorCage.PART, BlockArmorCage.Part.DUMMY);
        IBlockState core = cage.getDefaultState()
                .withProperty(BlockArmorCage.FACING, facing)
                .withProperty(BlockArmorCage.PART, BlockArmorCage.Part.CORE);
        // Place the core first: the lamp cell reads the core state for its light level when the
        // dummy cells below it are placed, so the light engine updates during construction.
        world.setBlockState(corePos, core, 2);
        TileEntity coreTe = world.getTileEntity(corePos);
        if (coreTe instanceof TileEntityArmorCage) {
            ((TileEntityArmorCage) coreTe).setOwner(player);
        }
        for (int i = 1; i < cells.length; i++) {
            world.setBlockState(cells[i], dummy, 2);
        }
        for (int i = 1; i < cells.length; i++) {
            TileEntity te = world.getTileEntity(cells[i]);
            if (te instanceof TileEntityArmorCagePart) {
                ((TileEntityArmorCagePart) te).setCorePos(corePos);
            }
            world.notifyBlockUpdate(cells[i], dummy, dummy, 3);
        }
        for (BlockPos cell : cells) {
            world.notifyNeighborsOfStateChange(cell, cage, true);
        }

        SoundType sound = cage.getSoundType(core, world, corePos, player);
        world.playSound(null, corePos, sound.getPlaceSound(), SoundCategory.BLOCKS,
                (sound.getVolume() + 1F) / 2F, sound.getPitch() * 0.8F);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World worldIn, List<String> tooltip,
                               ITooltipFlag flagIn) {
        Names.addDescription(tooltip, Names.translationOr(TOOLTIP_KEY, TOOLTIP_FALLBACK));
    }
}
