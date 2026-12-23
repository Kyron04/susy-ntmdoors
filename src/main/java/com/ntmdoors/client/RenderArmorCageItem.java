// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.block.BlockArmorCage;
import com.ntmdoors.block.BlockArmorCageRamp;
import com.ntmdoors.block.BlockArmorCageWall;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.Map;

/**
 * 3D inventory, hand and ground renderer for the armor cage and armor cage ramp items. Each OBJ is
 * normalised into one block of item space using the same centring approach as
 * {@link RenderDoorItem}; the cage item shows the cage without its ramp.
 */
@SideOnly(Side.CLIENT)
public class RenderArmorCageItem extends TileEntityItemStackRenderer {

    public static final RenderArmorCageItem INSTANCE = new RenderArmorCageItem();
    /** Per-model item normalisation; bounds only change on a resource reload. */
    private static final Map<ResourceLocation, ItemBounds> BOUNDS = new HashMap<>();

    public static void clearCache() {
        BOUNDS.clear();
    }

    @Override
    public void renderByItem(ItemStack stack, float partialTicks) {
        Block block = Block.getBlockFromItem(stack.getItem());
        ResourceLocation modelLocation;
        if (block instanceof BlockArmorCage) {
            modelLocation = block instanceof BlockArmorCageWall
                    ? RenderArmorCage.WALL_CAGE_MODEL : RenderArmorCage.CAGE_MODEL;
        } else if (block instanceof BlockArmorCageRamp) {
            modelLocation = RenderArmorCage.RAMP_MODEL;
        } else {
            return;
        }
        ObjModel model = ObjModel.get(modelLocation);
        if (model == null) return;

        ItemBounds info = BOUNDS.get(modelLocation);
        if (info == null) {
            float sizeX = model.maxX() - model.minX();
            float sizeY = model.maxY() - model.minY();
            float sizeZ = model.maxZ() - model.minZ();
            float size = Math.max(sizeX, Math.max(sizeY, sizeZ));
            if (size <= 0F) return;
            info = new ItemBounds(1F / size,
                    (model.minX() + model.maxX()) * 0.5F,
                    (model.minY() + model.maxY()) * 0.5F,
                    (model.minZ() + model.maxZ()) * 0.5F);
            BOUNDS.put(modelLocation, info);
        }

        // Fullbright item preview, matching the door and fence item renderers; placed blocks still
        // use normal world lighting through the TESR.
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean alphaTest = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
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

        RenderArmorCage.drawSolid(model, true);
        RenderArmorCage.drawGlass(model, RenderArmorCage.CLOSED_PANELS, RenderArmorCage.GLASS_TINT_ALPHA);

        GlStateManager.disableBlend();
        if (!alphaTest) GlStateManager.disableAlpha();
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
