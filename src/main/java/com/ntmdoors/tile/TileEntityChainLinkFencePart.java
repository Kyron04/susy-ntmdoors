// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;

/**
 * Non-core cell of a 3 by 3 chain-link fence panel or corner: remembers where the core render
 * anchor is. It stores no other state and does not tick.
 */
public class TileEntityChainLinkFencePart extends TileEntity {

    @Nullable
    private BlockPos corePos;

    public void setCorePos(@Nullable BlockPos core) {
        this.corePos = core == null ? null : core.toImmutable();
        markDirty();
    }

    @Nullable
    public BlockPos getCorePos() {
        return corePos;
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
}
