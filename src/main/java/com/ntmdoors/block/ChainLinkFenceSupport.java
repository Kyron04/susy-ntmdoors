// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

/**
 * Shared helpers for mounting safety signs on the static chain-link fence sets.
 *
 * <p>Only the static 1x2, wide, 2x2 and 3x3 chain-link fence blocks count; fence gates are
 * excluded because they move. The mount plane is derived from the clicked fence piece's per-cell
 * selection bounds: the sign stays in the adjacent air cell and its plate is shifted back to the
 * fence's nearest surface along the clicked side. Straight panels therefore sit flush on the 1 px
 * panel face (0.46875 block inset), while corner, junction and edge clicks stop at the nearest arm,
 * rim or cell boundary (inset 0 to 0.5).</p>
 */
public final class ChainLinkFenceSupport {

    /** Largest possible inset: the middle plane of the fence cell (0.5 block). */
    public static final double MAX_MOUNT_INSET = 0.5D;

    private ChainLinkFenceSupport() {
    }

    /** Whether {@code block} is one of the mod's static chain-link fence blocks. */
    public static boolean isChainLinkFence(Block block) {
        return block instanceof BlockChainLinkFence
                || block instanceof BlockChainLinkFenceWide
                || block instanceof BlockChainLinkFence2x2
                || block instanceof BlockChainLinkFence3x3
                || block instanceof BlockChainLinkFenceWideCorner;
    }

    /** Whether {@code state} belongs to one of the mod's static chain-link fence blocks. */
    public static boolean isChainLinkFence(IBlockState state) {
        return state != null && isChainLinkFence(state.getBlock());
    }

    /**
     * Distance in blocks from the shared cell boundary between the fence cell and the adjacent
     * sign cell to the fence's nearest surface along a horizontal side. A straight panel's 1 px
     * face sits 0.46875 block in; a face at the cell boundary gives 0. Non-fence or vertical sides
     * return 0.
     */
    public static double mountInset(IBlockAccess world, BlockPos fencePos, IBlockState fenceState,
                                    EnumFacing side) {
        if (world == null || fencePos == null || !isChainLinkFence(fenceState)
                || side == null || side.getAxis() == EnumFacing.Axis.Y) {
            return 0D;
        }
        AxisAlignedBB bounds = fenceState.getBlock().getBoundingBox(fenceState, world, fencePos);
        double inset;
        switch (side.getAxis()) {
            case X:
                inset = side.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE
                        ? 1.0D - bounds.maxX : bounds.minX;
                break;
            case Z:
                inset = side.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE
                        ? 1.0D - bounds.maxZ : bounds.minZ;
                break;
            default:
                return 0D;
        }
        return Math.max(0D, Math.min(MAX_MOUNT_INSET, inset));
    }
}
