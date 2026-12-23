// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.energy;

import com.ntmdoors.block.BlockArmorCage;
import com.ntmdoors.block.BlockCompactCognitiveDampener;
import com.ntmdoors.block.BlockEmancipationGrill;
import com.ntmdoors.tile.TileEntityArmorCage;
import com.ntmdoors.tile.TileEntityCompactCognitiveDampener;
import com.ntmdoors.tile.TileEntityEmancipationGrill;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/** Resolves clicks and stored link positions to the core tile of an eligible powered device. */
public final class EnergyDevices {

    @Nullable
    public static TileEntity findCore(@Nullable World world, @Nullable BlockPos pos) {
        if (world == null || pos == null || !world.isBlockLoaded(pos)) return null;
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();

        if (block instanceof BlockEmancipationGrill) {
            BlockPos corePos = ((BlockEmancipationGrill) block).corePos(pos, state);
            TileEntity te = world.getTileEntity(corePos);
            if (!(te instanceof TileEntityEmancipationGrill)) return null;
            TileEntityEmancipationGrill core = ((TileEntityEmancipationGrill) te).getSecurityCore();
            return core != null && core.getPos().equals(corePos) ? core : null;
        }

        if (block instanceof BlockArmorCage) {
            // The decorative Armor Cage Ramp is a separate block type and is intentionally excluded.
            TileEntityArmorCage cage = ((BlockArmorCage) block).getCoreTile(world, pos, state);
            return cage != null && cage.isCageCore() ? cage : null;
        }

        if (block instanceof BlockCompactCognitiveDampener) {
            TileEntity te = world.getTileEntity(pos);
            return te instanceof TileEntityCompactCognitiveDampener ? te : null;
        }

        return null;
    }

    /** True when {@code pos} is the core position of an eligible device. */
    public static boolean isDeviceCore(@Nullable World world, @Nullable BlockPos pos) {
        TileEntity core = findCore(world, pos);
        return core != null && core.getPos().equals(pos);
    }

    private EnergyDevices() {
    }
}
