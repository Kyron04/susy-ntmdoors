// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.block.BlockBarredFence;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.opengl.GL11;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * 3D inventory, hand and ground renderer for the three barred fence items. Each fence OBJ is
 * normalised into one block of item space using the same centring approach as {@link RenderDoorItem}.
 */
@SideOnly(Side.CLIENT)
public class RenderBarredFenceItem extends TileEntityItemStackRenderer {

    public static final RenderBarredFenceItem INSTANCE = new RenderBarredFenceItem();
    /** Per-kind item normalisation; bounds only change on a resource reload. */
    private static final Map<BlockBarredFence.Kind, ItemBounds> BOUNDS =
            new EnumMap<>(BlockBarredFence.Kind.class);

    public static void clearCache() {
        BOUNDS.clear();
    }

    @Override
    public void renderByItem(ItemStack stack, float partialTicks) {
        Block block = Block.getBlockFromItem(stack.getItem());
        if (!(block instanceof BlockBarredFence)) return;
        BlockBarredFence fence = (BlockBarredFence) block;
        ObjModel model = ObjModel.get(fence.kind().model);
        if (model == null) return;

        ItemBounds info = BOUNDS.get(fence.kind());
        if (info == null) {
            float[] b = model.bounds(Collections.singleton(RenderBarredFence.GROUP));
            if (b == null) {
                b = new float[]{model.minX(), model.minY(), model.minZ(),
                        model.maxX(), model.maxY(), model.maxZ()};
            }
            float sizeX = b[3] - b[0];
            float sizeY = b[4] - b[1];
            float sizeZ = b[5] - b[2];
            float size = Math.max(sizeX, Math.max(sizeY, sizeZ));
            if (size <= 0F) return;
            info = new ItemBounds(1F / size,
                    (b[0] + b[3]) * 0.5F,
                    (b[1] + b[4]) * 0.5F,
                    (b[2] + b[5]) * 0.5F);
            BOUNDS.put(fence.kind(), info);
        }

        // Like the door items, the inventory preview is fullbright so the near-black texture
        // stays readable; placed fences still use normal world lighting through the TESR.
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

        // RenderItem translates items by (-0.5, -0.5, -0.5); put the normalised model centre at
        // (0.5, 0.5, 0.5) so the 2-block-tall model sits centred in the item slot.
        GlStateManager.translate(0.5F, 0.5F, 0.5F);
        GlStateManager.scale(info.scale, info.scale, info.scale);
        GlStateManager.translate(-info.cx, -info.cy, -info.cz);

        Minecraft.getMinecraft().getTextureManager().bindTexture(RenderBarredFence.TEXTURE);
        model.draw(RenderBarredFence.GROUP);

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
