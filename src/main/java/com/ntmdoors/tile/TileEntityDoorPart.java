// SPDX-License-Identifier: LGPL-3.0-only
package com.ntmdoors.tile;

import com.ntmdoors.block.BlockDoorGeneric;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;

/** Non-core cell of a door: remembers where the core is. Does not tick. */
public class TileEntityDoorPart extends TileEntitySynced {

    @Nullable
    public BlockPos corePos;

    public void setCorePos(@Nullable BlockPos core) {
        if (core == null ? corePos == null : core.equals(corePos)) return;
        this.corePos = core == null ? null : core.toImmutable();
        sync();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (corePos != null) tag.setLong("core", corePos.toLong());
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        corePos = tag.hasKey("core") ? BlockPos.fromLong(tag.getLong("core")) : null;
    }

    /**
     * A copied or moved part keeps the original absolute core position. If that core no longer
     * owns this cell, ask the local core to adopt the part on its next tick. If no local core
     * exists, drop the stale link so it can never dismantle the original door.
     */
    private void rebindCore() {
        if (world == null || world.isRemote) return;
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockDoorGeneric)) return;
        BlockDoorGeneric door = (BlockDoorGeneric) state.getBlock();
        if (state.getValue(BlockDoorGeneric.PART) != BlockDoorGeneric.Part.DUMMY) return;
        if (corePos != null) {
            if (!world.isBlockLoaded(corePos)) return;
            if (door.claimsCell(world, corePos, pos)) return;
        }
        BlockPos owner = door.findCore(world, pos, state);
        if (owner == null) {
            if (corePos != null) {
                corePos = null;
                markDirty();
            }
            return;
        }
        TileEntity te = world.getTileEntity(owner);
        if (te instanceof TileEntityDoorGeneric) {
            ((TileEntityDoorGeneric) te).schedulePartRebind();
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        rebindCore();
    }
}
