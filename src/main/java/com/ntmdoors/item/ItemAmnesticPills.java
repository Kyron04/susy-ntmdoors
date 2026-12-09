// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.util.Names;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Amnestic Pills. The item and tooltip are registered; the cognito-hazard effect is not implemented
 * yet.
 */
public class ItemAmnesticPills extends Item {

    public ItemAmnesticPills() {
        setRegistryName(NTMDoors.MODID, "amnestic_pills");
        setTranslationKey(NTMDoors.MODID + ".amnestic_pills");
        setCreativeTab(NTMDoors.TAB);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        Names.addDescription(tooltip, "Temporarily negates the effects of cognito hazards");
    }
}
