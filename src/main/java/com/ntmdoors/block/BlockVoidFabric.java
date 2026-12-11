// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import com.ntmdoors.NTMDoors;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Pure-black fabric used as the floor of a Stasis plot.
 *
 * <p>The generated 2x2 center pad uses {@code locked=true}. Locked fabric cannot be mined at
 * all, even in creative, and blast resistance is effectively infinite, so a player can never
 * remove their return pad and strand themselves. Player-placed fabric uses the default
 * {@code locked=false} state and behaves like a normal breakable block.</p>
 */
public class BlockVoidFabric extends Block {

    public static final PropertyBool LOCKED = PropertyBool.create("locked");

    public BlockVoidFabric() {
        super(Material.ROCK);
        setRegistryName(NTMDoors.MODID, "void_fabric");
        setTranslationKey(NTMDoors.MODID + ".void_fabric");
        setCreativeTab(NTMDoors.TAB);
        setHardness(0.6F);
        setResistance(6000000.0F);
        setSoundType(SoundType.CLOTH);
        setDefaultState(blockState.getBaseState().withProperty(LOCKED, Boolean.FALSE));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, LOCKED);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(LOCKED) ? 1 : 0;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(LOCKED, meta == 1);
    }

    @Override
    public float getPlayerRelativeBlockHardness(IBlockState state, EntityPlayer player,
                                                World world, BlockPos pos) {
        return state.getValue(LOCKED) ? -1.0F
                : super.getPlayerRelativeBlockHardness(state, player, world, pos);
    }

    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos,
                                   EntityPlayer player, boolean willHarvest) {
        if (state.getValue(LOCKED)) {
            // Correct any client-side prediction if something still tried to remove it.
            world.notifyBlockUpdate(pos, state, state, 3);
            return false;
        }
        return super.removedByPlayer(state, world, pos, player, willHarvest);
    }
}
