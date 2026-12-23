// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.block;

/**
 * Wall-mounted (semicircle) variant of the Black Mesa Approved Armor Cage. It shares all behaviour
 * with {@link BlockArmorCage}; only the footprint differs: 3 wide x 5 high x 2 deep cells (30 cells)
 * with the rear row removed and a flat back flush against the wall behind the stand.
 */
public class BlockArmorCageWall extends BlockArmorCage {

    public BlockArmorCageWall() {
        super(REGISTRY_NAME_WALL_MOUNT);
    }

    /** The wall-mounted cage has only local z rows -1 (front) and 0 (core/back). */
    @Override
    protected int maxLocalZ() {
        return 0;
    }
}
