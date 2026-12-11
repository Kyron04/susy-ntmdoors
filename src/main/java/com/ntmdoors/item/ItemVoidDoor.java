// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockVoidDoor;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Vanilla-door-style placement for the placeholder Stasis panels: the door can only be placed on
 * the top face of a solid block, and the panel is flush with the side the placing player was on.
 */
public class ItemVoidDoor extends ItemBlock {

    public ItemVoidDoor(BlockVoidDoor block) {
        super(block);
        setCreativeTab(NTMDoors.TAB);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing side, float hitX, float hitY, float hitZ) {
        if (side != EnumFacing.UP) return EnumActionResult.FAIL;
        return super.onItemUse(player, world, pos, hand, side, hitX, hitY, hitZ);
    }
}
