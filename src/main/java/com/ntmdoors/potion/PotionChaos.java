// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.potion;

import com.ntmdoors.NTMDoors;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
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
        drawIcon(x + 7, y + 8);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderHUDEffect(PotionEffect effect, Gui gui, int x, int y, float z, float alpha) {
        drawIcon(x + 4, y + 4);
    }

    /**
     * The vanilla {@code Gui.drawTexturedModalRect} helper assumes a 256x256 atlas, which would
     * sample only the top-left corner of this 16x16 icon. Draw the quad directly with 0..1 UVs.
     */
    @SideOnly(Side.CLIENT)
    private static void drawIcon(int x, int y) {
        Gui.drawRect(x - 1, y - 1, x + 17, y + 17, 0x80000000);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        Minecraft.getMinecraft().getTextureManager().bindTexture(ICON);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(x, y + 16, 0.0D).tex(0.0D, 1.0D).endVertex();
        buffer.pos(x + 16, y + 16, 0.0D).tex(1.0D, 1.0D).endVertex();
        buffer.pos(x + 16, y, 0.0D).tex(1.0D, 0.0D).endVertex();
        buffer.pos(x, y, 0.0D).tex(0.0D, 0.0D).endVertex();
        tessellator.draw();
    }
}
