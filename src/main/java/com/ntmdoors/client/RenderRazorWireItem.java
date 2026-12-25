// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.block.BlockRazorWire;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.opengl.GL11;

import java.util.Arrays;

/**
 * 3D inventory, hand and ground renderer for the Razor Wire item, normalising the three-group OBJ
 * into one block of item space and drawing the dark coil, bright clips/incoming frame and the
 * standalone item's outgoing end frame.
 */
@SideOnly(Side.CLIENT)
public class RenderRazorWireItem extends TileEntityItemStackRenderer {

    public static final RenderRazorWireItem INSTANCE = new RenderRazorWireItem();
    private static ItemBounds bounds;

    public static void clearCache() {
        bounds = null;
    }

    @Override
    public void renderByItem(ItemStack stack, float partialTicks) {
        Block block = Block.getBlockFromItem(stack.getItem());
        if (!(block instanceof BlockRazorWire)) return;
        ObjModel model = ObjModel.get(RenderRazorWire.MODEL);
        if (model == null) return;

        if (bounds == null) {
            float[] b = model.bounds(Arrays.asList(RenderRazorWire.GROUP_LOOPS,
                    RenderRazorWire.GROUP_DETAIL, RenderRazorWire.GROUP_END));
            if (b == null) {
                b = new float[]{model.minX(), model.minY(), model.minZ(),
                        model.maxX(), model.maxY(), model.maxZ()};
            }
            float sizeX = b[3] - b[0];
            float sizeY = b[4] - b[1];
            float sizeZ = b[5] - b[2];
            float size = Math.max(sizeX, Math.max(sizeY, sizeZ));
            if (size <= 0F) return;
            bounds = new ItemBounds(1F / size,
                    (b[0] + b[3]) * 0.5F,
                    (b[1] + b[4]) * 0.5F,
                    (b[2] + b[5]) * 0.5F);
        }

        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean alpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        if (lighting) GlStateManager.disableLighting();
        if (cull) GlStateManager.disableCull();

        GlStateManager.pushMatrix();
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);

        GlStateManager.translate(0.5F, 0.5F, 0.5F);
        GlStateManager.scale(bounds.scale, bounds.scale, bounds.scale);
        GlStateManager.translate(-bounds.cx, -bounds.cy, -bounds.cz);

        Minecraft.getMinecraft().getTextureManager().bindTexture(RenderRazorWire.TEX_DARK);
        model.draw(RenderRazorWire.GROUP_LOOPS);
        Minecraft.getMinecraft().getTextureManager().bindTexture(RenderRazorWire.TEX_STEEL);
        model.draw(RenderRazorWire.GROUP_DETAIL);
        model.draw(RenderRazorWire.GROUP_END);

        GlStateManager.disableBlend();
        if (!alpha) GlStateManager.disableAlpha();
        GlStateManager.popMatrix();

        if (cull) GlStateManager.enableCull();
        if (lighting) GlStateManager.enableLighting();
    }

    private static final class ItemBounds {
        final float scale, cx, cy, cz;

        ItemBounds(float scale, float cx, float cy, float cz) {
            this.scale = scale;
            this.cx = cx;
            this.cy = cy;
            this.cz = cz;
        }
    }
}
