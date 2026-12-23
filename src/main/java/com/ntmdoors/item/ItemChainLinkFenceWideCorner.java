// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockChainLinkFenceWideCorner;

import net.minecraft.item.ItemBlock;

/**
 * Item form for the single-cell 1 by 2 chain-link fence corners. The standard ItemBlock placement
 * uses the block's facing-toward-player state; a corner needs no partner cells.
 */
public class ItemChainLinkFenceWideCorner extends ItemBlock {

    public ItemChainLinkFenceWideCorner(BlockChainLinkFenceWideCorner block) {
        super(block);
        setCreativeTab(NTMDoors.TAB);
    }
}
