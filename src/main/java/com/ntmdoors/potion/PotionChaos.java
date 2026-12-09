// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.potion;

import com.ntmdoors.NTMDoors;

import net.minecraft.client.gui.Gui;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Collections;
import java.util.List;

/**
 * The Cognitive Dampener's lethal Chaos effect. It is not brewed or obtained from a potion item;
 * the dampener applies it directly. A full Security Shroud set negates it, and milk does not cure
 * it. The countdown and death are handled by {@code TileEntityCognitiveDampener}.
 */
public class PotionChaos extends Potion {

    public static final PotionChaos INSTANCE = new PotionChaos();

    private static final ResourceLocation ICON =
            new ResourceLocation(NTMDoors.MODID, "textures/gui/chaos.png");

    public PotionChaos() {
        super(true, 0xFF4A12);
        setRegistryName(NTMDoors.MODID, "chaos");
        setPotionName("effect.ntmdoors.chaos");
    }

    /** The custom icon is drawn by the two render methods below, not from the vanilla atlas. */
    @Override
    public boolean hasStatusIcon() {
        return false;
    }

    /** Only the full Security Shroud or the dampener itself can remove Chaos. */
    @Override
    public List<ItemStack> getCurativeItems() {
        return Collections.emptyList();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(PotionEffect effect, Gui gui, int x, int y, float z) {
        PotionIcon.draw(ICON, x + 7, y + 8);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderHUDEffect(PotionEffect effect, Gui gui, int x, int y, float z, float alpha) {
        PotionIcon.draw(ICON, x + 4, y + 4);
    }
}
