// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.block.BlockChainLinkFence;
import com.ntmdoors.block.BlockChainLinkFence2x2;
import com.ntmdoors.block.BlockChainLinkFence3x3;
import com.ntmdoors.block.BlockChainLinkFenceWide;
import com.ntmdoors.block.BlockChainLinkFenceWideCorner;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.opengl.GL11;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 3D inventory, hand and ground renderer for the chain-link fence items. Each fence OBJ is
 * normalised into one block of item space using the same centring approach as {@link RenderDoorItem}.
 */
@SideOnly(Side.CLIENT)
public class RenderChainLinkFenceItem extends TileEntityItemStackRenderer {

    public static final RenderChainLinkFenceItem INSTANCE = new RenderChainLinkFenceItem();
    /** Per-model item normalisation; bounds only change on a resource reload. */
    private static final Map<ResourceLocation, ItemBounds> BOUNDS = new HashMap<>();

    public static void clearCache() {
        BOUNDS.clear();
    }

    @Override
    public void renderByItem(ItemStack stack, float partialTicks) {
        Block block = Block.getBlockFromItem(stack.getItem());
        ResourceLocation modelLocation;
        if (block instanceof BlockChainLinkFence) {
            modelLocation = ((BlockChainLinkFence) block).kind().model;
        } else if (block instanceof BlockChainLinkFenceWide) {
            modelLocation = ((BlockChainLinkFenceWide) block).kind().model;
        } else if (block instanceof BlockChainLinkFence2x2) {
            modelLocation = ((BlockChainLinkFence2x2) block).kind().model;
        } else if (block instanceof BlockChainLinkFenceWideCorner) {
            modelLocation = ((BlockChainLinkFenceWideCorner) block).kind().model;
        } else if (block instanceof BlockChainLinkFence3x3) {
            modelLocation = ((BlockChainLinkFence3x3) block).kind().model;
        } else {
            return;
        }
        ObjModel model = ObjModel.get(modelLocation);
        if (model == null) return;

        ItemBounds info = BOUNDS.get(modelLocation);
        if (info == null) {
            float[] b = model.bounds(Collections.singleton(RenderChainLinkFence.GROUP));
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
            BOUNDS.put(modelLocation, info);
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
        // (0.5, 0.5, 0.5) so the model sits centred in the item slot.
        GlStateManager.translate(0.5F, 0.5F, 0.5F);
        GlStateManager.scale(info.scale, info.scale, info.scale);
        GlStateManager.translate(-info.cx, -info.cy, -info.cz);

        Minecraft.getMinecraft().getTextureManager().bindTexture(RenderChainLinkFence.TEXTURE);
        model.draw(RenderChainLinkFence.GROUP);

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
