// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.door.DoorDecls;
import com.ntmdoors.tile.TileEntityDoorGeneric;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Activation effects for the Shroud Tech Artificial Gateway.
 *
 * <p>The ring energy is baked into the door model as 24 arc segments per side, generated at the
 * exact glass radii and depth. The renderer only draws the first N segments for the current fill.
 * The doorway field is an opaque black plane with a pure white outline, drawn inside the frame
 * opening and behind the glass pass.</p>
 */
@SideOnly(Side.CLIENT)
public final class RenderShroudGateway {

    private static final ResourceLocation ENERGY = new ResourceLocation(NTMDoors.MODID,
            "textures/models/doors/shroud_gateway_energy_field.png");

    /** Everything except the glass and the generated energy groups. */
    static final List<String> OPAQUE_GROUPS = Collections.unmodifiableList(Arrays.asList(
            "Frame", "Hazard", "Steel", "SteelDark",
            "InjectorLeftBody", "InjectorLeftPanel", "InjectorLeftCore", "InjectorLeftCap",
            "InjectorRightBody", "InjectorRightPanel", "InjectorRightCore", "InjectorRightCap"));
    /** The glass is drawn after the energy so it can blend over the ring fill. */
    static final List<String> GLASS_GROUPS = Collections.singletonList("Glass");

    private static final int ENERGY_SEGMENTS = 24;

    private RenderShroudGateway() {
    }

    /**
     * Draws the generated ring segments up to the current fill fraction. Segment 0 is at the
     * lower ring end, so the groups fill toward the top web in order.
     */
    public static void drawEnergy(TileEntityDoorGeneric te, ObjModel model, float partialTicks) {
        if (te.isBreached()) return;
        float progress = smoothstep(DoorDecls.SHROUD_RING_START, DoorDecls.SHROUD_RING_END,
                te.getOpenFraction(partialTicks));
        int count = Math.min(ENERGY_SEGMENTS, (int) Math.ceil(progress * ENERGY_SEGMENTS));
        if (count <= 0) return;

        EffectState state = beginEffect();
        try {
            bindEnergyTexture();
            alphaBlend();
            for (int i = 0; i < count; i++) {
                model.draw("EnergyRight" + i);
                model.draw("EnergyLeft" + i);
            }
        } finally {
            state.restore();
        }
    }

    /**
     * Draws the doorway field on the model's Field plane. The plane is at the frame threshold; the
     * surface is opaque black with a pure white outline and reveals from the top down.
     */
    public static void drawField(TileEntityDoorGeneric te, ObjModel model, float partialTicks) {
        if (te.isBreached()) return;
        World world = te.getWorld();
        if (world == null) return;
        float progress = smoothstep(DoorDecls.SHROUD_FIELD_START, DoorDecls.SHROUD_FIELD_END,
                te.getOpenFraction(partialTicks));
        if (progress <= 0.001F) return;
        float[] bounds = model.bounds(Collections.singletonList("Field"));
        if (bounds == null) return;

        double x0 = bounds[0];
        double y0 = bounds[1];
        double x1 = bounds[3];
        double y1 = bounds[4];
        double z = (bounds[2] + bounds[5]) * 0.5D;
        double height = y1 - y0;
        double bottom = y1 - height * progress;

        EffectState state = beginEffect();
        try {
            Tessellator tessellator = Tessellator.getInstance();
            BufferBuilder buffer = tessellator.getBuffer();

            // Opaque, depth-writing void surface: nothing behind the portal can render over it.
            GlStateManager.disableBlend();
            GlStateManager.enableDepth();
            GlStateManager.depthMask(true);
            GlStateManager.disableTexture2D();
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            addFieldSurface(buffer, x0, x1, y1, bottom, z);
            tessellator.draw();
        } finally {
            state.restore();
        }
    }

    /**
     * Tiles the revealed area into a black centre and a white border. The pieces share edges but
     * never overlap, so the two colours cannot z-fight.
     */
    private static void addFieldSurface(BufferBuilder buffer, double x0, double x1, double y1,
                                        double bottom, double z) {
        double width = 0.02D;
        double height = y1 - bottom;
        if (height <= width * 2) {
            // The first sliver of the reveal is all border.
            addQuadColor(buffer, x0, bottom, x1, y1, z, 1.0F, 1.0F, 1.0F, 1.0F);
            return;
        }
        // Black centre, inset so it never overlaps the white border.
        addQuadColor(buffer, x0 + width, bottom + width, x1 - width, y1 - width, z,
                0.0F, 0.0F, 0.0F, 1.0F);
        // Left and right strips span the full revealed height.
        addQuadColor(buffer, x0, bottom, x0 + width, y1, z, 1.0F, 1.0F, 1.0F, 1.0F);
        addQuadColor(buffer, x1 - width, bottom, x1, y1, z, 1.0F, 1.0F, 1.0F, 1.0F);
        // Top and bottom strips fill only the inner width, meeting the side strips exactly.
        addQuadColor(buffer, x0 + width, y1 - width, x1 - width, y1, z,
                1.0F, 1.0F, 1.0F, 1.0F);
        addQuadColor(buffer, x0 + width, bottom, x1 - width, bottom + width, z,
                1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void addQuadColor(BufferBuilder buffer, double x0, double y0, double x1, double y1,
                                     double z, float red, float green, float blue, float alpha) {
        buffer.pos(x0, y0, z).color(red, green, blue, alpha).endVertex();
        buffer.pos(x1, y0, z).color(red, green, blue, alpha).endVertex();
        buffer.pos(x1, y1, z).color(red, green, blue, alpha).endVertex();
        buffer.pos(x0, y1, z).color(red, green, blue, alpha).endVertex();
    }

    private static void bindEnergyTexture() {
        Minecraft.getMinecraft().getTextureManager().bindTexture(ENERGY);
        setTextureParameters(GL11.GL_REPEAT, GL11.GL_LINEAR);
    }

    private static void setTextureParameters(int wrap, int filter) {
        GlStateManager.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, wrap);
        GlStateManager.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, wrap);
        GlStateManager.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
        GlStateManager.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
    }

    private static void alphaBlend() {
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
    }

    private static EffectState beginEffect() {
        EffectState state = new EffectState();
        GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.enableDepth();
        GlStateManager.disableAlpha();
        GlStateManager.depthMask(false);
        GlStateManager.enableTexture2D();
        GlStateManager.color(1F, 1F, 1F, 1F);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        return state;
    }

    private static float smoothstep(float start, float end, float value) {
        float t = (value - start) / (end - start);
        t = t < 0F ? 0F : (t > 1F ? 1F : t);
        return t * t * (3F - 2F * t);
    }

    /** Captures and restores the fixed-function state changed by the energy passes. */
    private static final class EffectState {
        private final boolean lighting;
        private final boolean cull;
        private final boolean blend;
        private final boolean texture;
        private final boolean alphaTest;
        private final boolean depthTest;
        private final boolean depthMask;
        private final int activeTexture;
        private final int srcRgb;
        private final int dstRgb;
        private final int srcAlpha;
        private final int dstAlpha;
        private final float brightnessX;
        private final float brightnessY;

        private EffectState() {
            lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
            cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
            blend = GL11.glIsEnabled(GL11.GL_BLEND);
            texture = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
            alphaTest = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
            depthTest = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
            depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
            activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
            srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
            dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
            srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
            dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
            brightnessX = OpenGlHelper.lastBrightnessX;
            brightnessY = OpenGlHelper.lastBrightnessY;
        }

        private void restore() {
            GlStateManager.color(1F, 1F, 1F, 1F);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
                    brightnessX, brightnessY);
            GlStateManager.depthMask(depthMask);
            GlStateManager.tryBlendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            if (blend) GlStateManager.enableBlend(); else GlStateManager.disableBlend();
            if (cull) GlStateManager.enableCull(); else GlStateManager.disableCull();
            if (lighting) GlStateManager.enableLighting(); else GlStateManager.disableLighting();
            if (texture) GlStateManager.enableTexture2D(); else GlStateManager.disableTexture2D();
            if (alphaTest) GlStateManager.enableAlpha(); else GlStateManager.disableAlpha();
            if (depthTest) GlStateManager.enableDepth(); else GlStateManager.disableDepth();
            GlStateManager.setActiveTexture(activeTexture);
        }
    }
}
