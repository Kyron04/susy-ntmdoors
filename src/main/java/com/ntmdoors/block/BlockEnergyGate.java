// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.tile.TileEntityEnergyGate;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/**
 * Energy Gate. It reuses the Redstone Gate's cube shape and panel layout with blue panels. The
 * tile entity accepts EU, FE and RF on every face into its buffer, prevents conventional output,
 * and wirelessly distributes energy to linked powered devices. Its mechanics are inert while the
 * master energy config is disabled.
 */
public class BlockEnergyGate extends Block {

    public BlockEnergyGate() {
        super(Material.IRON);
        setRegistryName(NTMDoors.MODID, "energy_gate");
        setTranslationKey(NTMDoors.MODID + ".energy_gate");
        setCreativeTab(NTMDoors.TAB);
        setHardness(3F);
        setResistance(10F);
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 0);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileEntityEnergyGate();
    }

    /** Adds the tile entity to a legacy placeholder gate placed before it had logic. */
    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        ensureTileEntity(world, pos, state);
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        ensureTileEntity(world, pos, state);
    }

    @Nullable
    public static TileEntityEnergyGate ensureTileEntity(World world, BlockPos pos,
                                                        IBlockState state) {
        if (world == null || pos == null || state == null
                || !(state.getBlock() instanceof BlockEnergyGate)) {
            return null;
        }
        TileEntity existing = world.getTileEntity(pos);
        if (existing instanceof TileEntityEnergyGate) return (TileEntityEnergyGate) existing;
        if (world.isRemote) return null;
        TileEntity tile = ((BlockEnergyGate) state.getBlock()).createTileEntity(world, state);
        if (tile == null) return null;
        world.setTileEntity(pos, tile);
        world.notifyBlockUpdate(pos, state, state, 3);
        return tile instanceof TileEntityEnergyGate ? (TileEntityEnergyGate) tile : null;
    }
}
