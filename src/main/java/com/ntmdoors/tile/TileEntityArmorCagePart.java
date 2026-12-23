// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/**
 * Non-core cell of the armor cage or the armor cage ramp: remembers where the core render anchor
 * is. It stores no other state and does not tick. The core link is synced to clients so selection
 * and client-side movement collision can resolve the cell's slice of the multiblock.
 */
public class TileEntityArmorCagePart extends TileEntity {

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

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Nullable
    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 1, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        readFromNBT(pkt.getNbtCompound());
    }

    /** Keeps the saved core link when only the cell's OPEN blockstate changes. */
    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState,
                                 IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }
}
