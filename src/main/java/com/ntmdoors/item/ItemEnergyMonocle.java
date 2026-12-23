// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.item;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.util.HeldItems;
import com.ntmdoors.util.Names;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Energy Monocle. While held in either hand it shows only Energy Gate-to-device links in blue,
 * isolated from the Redstone Monocle's links. It does not display energy levels; One Probe does.
 */
public class ItemEnergyMonocle extends Item {

    public ItemEnergyMonocle() {
        setRegistryName(NTMDoors.MODID, "energy_monocle");
        setTranslationKey(NTMDoors.MODID + ".energy_monocle");
        setCreativeTab(NTMDoors.TAB);
        setMaxStackSize(1);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return TextFormatting.BLUE + super.getItemStackDisplayName(stack);
    }

    /** True when either hand holds an Energy Monocle. */
    public static boolean isHeldBy(EntityPlayer player) {
        return HeldItems.holds(player, ItemEnergyMonocle.class);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip,
                               ITooltipFlag flag) {
        Names.addDescription(tooltip,
                "Reveals wireless Energy links while held.",
                "Blue: Energy Gate to powered device",
                "Only links within 4 chunks are shown.");
    }
}
