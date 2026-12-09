// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.util.Names;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * KYN's Keycard. It is a themed Creative Keycard: every creative bypass, console and viewer path
 * treats it exactly like the plain Creative Keycard.
 */
public class ItemKynKeycard extends ItemCreativeKeycard {

    public ItemKynKeycard() {
        super("kyn_keycard");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        Names.addDescription(tooltip, "Your favorite security propagandist");
    }
}
