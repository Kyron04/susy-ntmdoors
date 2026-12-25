// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockVentDeco;

import net.minecraft.item.ItemBlock;

/** Item form for the static Deco Vent block; placement orientation is handled by the block. */
public class ItemVentDeco extends ItemBlock {

    public ItemVentDeco(BlockVentDeco block) {
        super(block);
        setCreativeTab(NTMDoors.TAB);
    }
}
