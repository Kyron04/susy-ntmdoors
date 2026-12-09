// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.potion;

import com.ntmdoors.NTMDoors;

import net.minecraft.client.gui.Gui;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Amnestisised. The Amnestic Pills apply it for two minutes; while it is active the Cognitive
 * Dampener ignores the player. Its green status icon is a supplied 16x16 sprite.
 */
public class PotionAmnestisised extends Potion {

    public static final PotionAmnestisised INSTANCE = new PotionAmnestisised();

    private static final ResourceLocation ICON =
            new ResourceLocation(NTMDoors.MODID, "textures/gui/amnestisised.png");

    public PotionAmnestisised() {
        super(false, 0x2ECC40);
        setRegistryName(NTMDoors.MODID, "amnestisised");
        setPotionName("effect.ntmdoors.amnestisised");
        setBeneficial();
    }

    /** The custom icon is drawn by the two render methods below, not from the vanilla atlas. */
    @Override
    public boolean hasStatusIcon() {
        return false;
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
