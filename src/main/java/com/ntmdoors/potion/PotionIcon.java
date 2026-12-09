// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.potion;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Shared renderer for the dampener potions' 16x16 custom status icons. */
@SideOnly(Side.CLIENT)
final class PotionIcon {

    /**
     * The vanilla {@code Gui.drawTexturedModalRect} helper assumes a 256x256 atlas, which would
     * sample only the top-left corner of these 16x16 icons. Draw the quad directly with 0..1 UVs.
     */
    static void draw(ResourceLocation icon, int x, int y) {
        Gui.drawRect(x - 1, y - 1, x + 17, y + 17, 0x80000000);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        Minecraft.getMinecraft().getTextureManager().bindTexture(icon);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(x, y + 16, 0.0D).tex(0.0D, 1.0D).endVertex();
        buffer.pos(x + 16, y + 16, 0.0D).tex(1.0D, 1.0D).endVertex();
        buffer.pos(x + 16, y, 0.0D).tex(1.0D, 0.0D).endVertex();
        buffer.pos(x, y, 0.0D).tex(0.0D, 0.0D).endVertex();
        tessellator.draw();
    }

    private PotionIcon() {
    }
}
