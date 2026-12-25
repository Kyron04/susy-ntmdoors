// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.tile;

import com.ntmdoors.block.BlockChainLinkFence2x2;
import com.ntmdoors.block.BlockChainLinkFence3x3;
import com.ntmdoors.block.BlockChainLinkFenceWide;
import com.ntmdoors.block.BlockChainLinkFenceWideCorner;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;

/**
 * Render anchor for the lower cell of a 1x2 chain-link fence column, the left cell of a wide
 * 2-across fence, the lower-left cell of a 2x2 fence, a 1 by 2 wide corner or the core cell of a
 * 3 by 3 fence piece. It stores no state and does no ticking; the static OBJ is drawn from the
 * anchor.
 */
public class TileEntityChainLinkFence extends TileEntity {

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        IBlockState state = getWorld() == null ? null : getWorld().getBlockState(pos);
        if (state != null && state.getBlock() instanceof BlockChainLinkFence3x3) {
            BlockChainLinkFence3x3 fence = (BlockChainLinkFence3x3) state.getBlock();
            BlockPos[] cells = BlockChainLinkFence3x3.allCells(pos,
                    state.getValue(BlockChainLinkFence3x3.FACING), fence.kind());
            int minX = cells[0].getX();
            int maxX = cells[0].getX();
            int minY = cells[0].getY();
            int maxY = cells[0].getY();
            int minZ = cells[0].getZ();
            int maxZ = cells[0].getZ();
            for (BlockPos cell : cells) {
                minX = Math.min(minX, cell.getX());
                maxX = Math.max(maxX, cell.getX());
                minY = Math.min(minY, cell.getY());
                maxY = Math.max(maxY, cell.getY());
                minZ = Math.min(minZ, cell.getZ());
                maxZ = Math.max(maxZ, cell.getZ());
            }
            return new AxisAlignedBB(minX, minY, minZ, maxX + 1, maxY + 1, maxZ + 1);
        }
        if (state != null && state.getBlock() instanceof BlockChainLinkFenceWideCorner) {
            return new AxisAlignedBB(pos.getX(), pos.getY(), pos.getZ(),
                    pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
        }
        if (state != null && state.getBlock() instanceof BlockChainLinkFenceWide) {
            BlockPos other = BlockChainLinkFenceWide.partnerPos(pos, state);
            int minX = Math.min(pos.getX(), other.getX());
            int minZ = Math.min(pos.getZ(), other.getZ());
            int maxX = Math.max(pos.getX(), other.getX()) + 1;
            int maxZ = Math.max(pos.getZ(), other.getZ()) + 1;
            return new AxisAlignedBB(minX, pos.getY(), minZ, maxX, pos.getY() + 1, maxZ);
        }
        if (state != null && state.getBlock() instanceof BlockChainLinkFence2x2) {
            BlockPos[] cells = BlockChainLinkFence2x2.allCells(pos, state);
            int minX = cells[0].getX();
            int maxX = cells[0].getX();
            int minZ = cells[0].getZ();
            int maxZ = cells[0].getZ();
            for (BlockPos cell : cells) {
                minX = Math.min(minX, cell.getX());
                maxX = Math.max(maxX, cell.getX());
                minZ = Math.min(minZ, cell.getZ());
                maxZ = Math.max(maxZ, cell.getZ());
            }
            return new AxisAlignedBB(minX, pos.getY(), minZ,
                    maxX + 1, pos.getY() + 2, maxZ + 1);
        }
        return new AxisAlignedBB(pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1, pos.getY() + 2, pos.getZ() + 1);
    }

    /**
     * The default TESR limit is 64 blocks, which makes fences vanish long before the terrain
     * does. Let the normal chunk and frustum checks decide visibility instead.
     */
    @Override
    public double getMaxRenderDistanceSquared() {
        return Double.MAX_VALUE;
    }
}
