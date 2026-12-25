// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockSafetySign;
import com.ntmdoors.sign.SafetySignLayout;
import com.ntmdoors.sign.SafetySignTemplate;
import com.ntmdoors.sign.SafetySignText;
import com.ntmdoors.tile.TileEntitySafetySign;
import com.ntmdoors.util.Facings;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.opengl.GL11;

/**
 * Draws the flat safety sign face and the player's live body text in the template's contrast
 * colour. The face has no separate frame mesh: a single textured quad sits almost flush against
 * the wall (0.0005 block), with a polygon depth offset to prevent z-fighting, alpha-tested rounded
 * corners and only the four player lines drawn live.
 */
@SideOnly(Side.CLIENT)
public class RenderSafetySign extends DeviceRenderer<TileEntitySafetySign> {

    public static final ResourceLocation MODEL =
            new ResourceLocation(NTMDoors.MODID, "models/doors/safety_sign.obj");
    public static final String GROUP_FACE = "Face";

    private static final ResourceLocation[] FACE_TEXTURES = buildFaceTextures();

    private static ResourceLocation[] buildFaceTextures() {
        SafetySignTemplate[] templates = SafetySignTemplate.values();
        ResourceLocation[] textures = new ResourceLocation[templates.length];
        for (SafetySignTemplate template : templates) {
            textures[template.ordinal()] = new ResourceLocation(NTMDoors.MODID,
                    "textures/models/doors/safety_sign/" + template.getId() + ".png");
        }
        return textures;
    }

    /** Flat printed face texture for one template. */
    public static ResourceLocation faceTexture(SafetySignTemplate template) {
        return FACE_TEXTURES[template.ordinal()];
    }

    @Override
    protected void renderDevice(TileEntitySafetySign te, double x, double y, double z,
                                float partialTicks, int destroyStage, float alpha) {
        if (te.getWorld() == null) return;
        IBlockState state = te.getWorld().getBlockState(te.getPos());
        if (!(state.getBlock() instanceof BlockSafetySign)) return;
        ObjModel model = ObjModel.get(MODEL);
        if (model == null) return;

        EnumFacing facing = state.getValue(BlockSafetySign.FACING);
        SafetySignTemplate template = te.getTemplate();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5D, y, z + 0.5D);
        GlStateManager.rotate(Facings.yaw(facing), 0F, 1F, 0F);

        // The printed face has rounded transparent corners; cut them out instead of blending depth.
        // A small depth offset keeps the nearly flush face stable against the supporting wall.
        GlStateManager.enablePolygonOffset();
        GlStateManager.doPolygonOffset(-1.0F, -1.0F);
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        bindTexture(faceTexture(template));
        model.draw(GROUP_FACE);
        GlStateManager.disableAlpha();
        GlStateManager.disablePolygonOffset();

        if (te.hasText()) {
            FontRenderer font = Minecraft.getMinecraft().fontRenderer;
            GlStateManager.pushMatrix();
            // The text is self-lit so the chosen contrast palette stays readable in dim rooms.
            GlStateManager.disableLighting();
            GlStateManager.translate(0D, SafetySignLayout.TEXT_CENTER_Y, SafetySignLayout.TEXT_Z);
            // Face the viewer for a NORTH-authored sign: text X runs to the viewer's right and
            // font Y (downwards) maps to local -Y.
            GlStateManager.rotate(180F, 0F, 1F, 0F);
            GlStateManager.scale(SafetySignText.RENDER_SCALE, -SafetySignText.RENDER_SCALE,
                    SafetySignText.RENDER_SCALE);
            int colour = template.getTextColor();
            for (int i = 0; i < SafetySignText.LINE_COUNT; i++) {
                String line = te.getLine(i);
                if (line == null || line.isEmpty()) continue;
                int width = font.getStringWidth(line);
                if (width <= 0) continue;
                float fit = width > SafetySignText.MAX_LINE_WIDTH
                        ? SafetySignText.MAX_LINE_WIDTH / width : 1F;
                GlStateManager.pushMatrix();
                GlStateManager.translate(0F, SafetySignText.lineY(i), 0F);
                if (fit < 1F) GlStateManager.scale(fit, 1F, 1F);
                font.drawString(line, -width / 2, 0, colour, false);
                GlStateManager.popMatrix();
            }
            GlStateManager.color(1F, 1F, 1F, 1F);
            GlStateManager.enableLighting();
            GlStateManager.popMatrix();
        }

        GlStateManager.popMatrix();
    }
}
