// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockRazorWire;

import net.minecraft.item.ItemBlock;

/** Item form for the Razor Wire block; horizontal facing is set at placement by the block. */
public class ItemRazorWire extends ItemBlock {

    public ItemRazorWire(BlockRazorWire block) {
        super(block);
        setCreativeTab(NTMDoors.TAB);
    }
}
