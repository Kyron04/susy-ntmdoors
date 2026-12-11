// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.IRenderHandler;

import org.lwjgl.opengl.GL11;

import java.util.Random;

/**
 * Replaces the vanilla sky in the Stasis dimension with a black field and slow white streaks.
 *
 * <p>The renderer is camera-relative: the world is drawn around the eye, so the streaks form a
 * horizontal tube around the player and drift along Z. The black box hides the vanilla clear
 * colour and any leftover sky geometry; the streak pass writes depth so real terrain still
 * occludes it normally.</p>
 */
public final class StasisSkyRenderer extends IRenderHandler {

    private static final int STREAK_COUNT = 240;
    private static final float SKY_RADIUS = 100.0F;
    private static final double TWO_PI = Math.PI * 2.0D;
    private static final double Z_SPAN = 120.0D;

    private final double[] angle = new double[STREAK_COUNT];
    private final float[] radius = new float[STREAK_COUNT];
    private final float[] zBase = new float[STREAK_COUNT];
    private final float[] speed = new float[STREAK_COUNT];
    private final float[] length = new float[STREAK_COUNT];
    private final float[] alpha = new float[STREAK_COUNT];

    public StasisSkyRenderer() {
        Random random = new Random(0x51A715L);
        for (int i = 0; i < STREAK_COUNT; i++) {
            angle[i] = random.nextDouble() * TWO_PI;
            radius[i] = 18.0F + random.nextFloat() * 46.0F;
            zBase[i] = random.nextFloat() * 120.0F - 60.0F;
            speed[i] = 1.5F + random.nextFloat() * 4.5F;
            length[i] = 2.0F + random.nextFloat() * 6.0F;
            alpha[i] = 0.12F + random.nextFloat() * 0.55F;
        }
    }

    @Override
    public void render(float partialTicks, WorldClient world, Minecraft mc) {
        if (mc.player == null) return;

        GlStateManager.pushMatrix();
        GlStateManager.pushAttrib();
        GlStateManager.disableFog();
        GlStateManager.disableLighting();
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.disableBlend();
        GlStateManager.color(0.0F, 0.0F, 0.0F, 1.0F);
        drawBlackBox();

        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE);
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        double time = (System.currentTimeMillis() % 3_600_000L) / 1000.0D;
        GL11.glLineWidth(2.0F);
        GL11.glBegin(GL11.GL_LINES);
        for (int i = 0; i < STREAK_COUNT; i++) {
            float drift = (float) ((zBase[i] + time * speed[i] + 60.0D) % Z_SPAN) - 60.0F;
            float x = (float) Math.cos(angle[i]) * radius[i];
            float y = (float) Math.sin(angle[i]) * radius[i];
            GL11.glColor4f(1.0F, 1.0F, 1.0F, alpha[i]);
            GL11.glVertex3f(x, y, drift);
            GL11.glVertex3f(x, y, drift + length[i]);
        }
        GL11.glEnd();
        GL11.glLineWidth(1.0F);
        GlStateManager.resetColor();

        GlStateManager.popAttrib();
        GlStateManager.popMatrix();
    }

    private static void drawBlackBox() {
        float r = SKY_RADIUS;
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex3f(-r, -r, -r);
        GL11.glVertex3f(r, -r, -r);
        GL11.glVertex3f(r, r, -r);
        GL11.glVertex3f(-r, r, -r);

        GL11.glVertex3f(-r, -r, r);
        GL11.glVertex3f(-r, r, r);
        GL11.glVertex3f(r, r, r);
        GL11.glVertex3f(r, -r, r);

        GL11.glVertex3f(-r, -r, -r);
        GL11.glVertex3f(-r, -r, r);
        GL11.glVertex3f(-r, r, r);
        GL11.glVertex3f(-r, r, -r);

        GL11.glVertex3f(r, -r, -r);
        GL11.glVertex3f(r, r, -r);
        GL11.glVertex3f(r, r, r);
        GL11.glVertex3f(r, -r, r);

        GL11.glVertex3f(-r, -r, -r);
        GL11.glVertex3f(r, -r, -r);
        GL11.glVertex3f(r, -r, r);
        GL11.glVertex3f(-r, -r, r);

        GL11.glVertex3f(-r, r, -r);
        GL11.glVertex3f(-r, r, r);
        GL11.glVertex3f(r, r, r);
        GL11.glVertex3f(r, r, -r);
        GL11.glEnd();
    }
}
