// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.opengl.GL11;

import java.util.List;

/** Shared translucent box drawing for the Motion Sensor and Compact Cognitive Dampener overlays. */
@SideOnly(Side.CLIENT)
final class DeviceAreaBoxes {

    static void render(BlockPos origin, List<BlockPos> cells, double x, double y, double z,
                       float faceRed, float faceGreen, float faceBlue, float faceAlpha,
                       float edgeRed, float edgeGreen, float edgeBlue, float edgeAlpha) {
        if (cells.isEmpty()) return;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.disableCull();
        GlStateManager.disableLighting();
        GlStateManager.disableColorMaterial();
        GlStateManager.depthMask(false);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();

        // Faint faces. The colour is written per vertex because GUI and other mods can change the
        // global GL colour between frames, which used to turn these boxes white.
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
        for (BlockPos cell : cells) {
            double cx = cell.getX() - origin.getX();
            double cy = cell.getY() - origin.getY();
            double cz = cell.getZ() - origin.getZ();
            addFaces(buffer, cx, cy, cz, faceRed, faceGreen, faceBlue, faceAlpha);
        }
        tessellator.draw();

        // Brighter wireframe so the individual boxes stay readable.
        buffer.begin(GL11.GL_LINES, DefaultVertexFormats.POSITION_COLOR);
        for (BlockPos cell : cells) {
            double cx = cell.getX() - origin.getX();
            double cy = cell.getY() - origin.getY();
            double cz = cell.getZ() - origin.getZ();
            addEdges(buffer, cx, cy, cz, edgeRed, edgeGreen, edgeBlue, edgeAlpha);
        }
        tessellator.draw();

        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.popMatrix();
    }

    private static void addFaces(BufferBuilder buffer, double x, double y, double z,
                                 float red, float green, float blue, float alpha) {
        double x2 = x + 1, y2 = y + 1, z2 = z + 1;

        // bottom / top
        vertex(buffer, x, y, z, red, green, blue, alpha);
        vertex(buffer, x2, y, z, red, green, blue, alpha);
        vertex(buffer, x2, y, z2, red, green, blue, alpha);
        vertex(buffer, x, y, z2, red, green, blue, alpha);

        vertex(buffer, x, y2, z, red, green, blue, alpha);
        vertex(buffer, x, y2, z2, red, green, blue, alpha);
        vertex(buffer, x2, y2, z2, red, green, blue, alpha);
        vertex(buffer, x2, y2, z, red, green, blue, alpha);

        // north / south
        vertex(buffer, x, y, z, red, green, blue, alpha);
        vertex(buffer, x, y2, z, red, green, blue, alpha);
        vertex(buffer, x2, y2, z, red, green, blue, alpha);
        vertex(buffer, x2, y, z, red, green, blue, alpha);

        vertex(buffer, x, y, z2, red, green, blue, alpha);
        vertex(buffer, x2, y, z2, red, green, blue, alpha);
        vertex(buffer, x2, y2, z2, red, green, blue, alpha);
        vertex(buffer, x, y2, z2, red, green, blue, alpha);

        // west / east
        vertex(buffer, x, y, z, red, green, blue, alpha);
        vertex(buffer, x, y, z2, red, green, blue, alpha);
        vertex(buffer, x, y2, z2, red, green, blue, alpha);
        vertex(buffer, x, y2, z, red, green, blue, alpha);

        vertex(buffer, x2, y, z, red, green, blue, alpha);
        vertex(buffer, x2, y2, z, red, green, blue, alpha);
        vertex(buffer, x2, y2, z2, red, green, blue, alpha);
        vertex(buffer, x2, y, z2, red, green, blue, alpha);
    }

    private static void addEdges(BufferBuilder buffer, double x, double y, double z,
                                 float red, float green, float blue, float alpha) {
        double x2 = x + 1, y2 = y + 1, z2 = z + 1;

        line(buffer, x, y, z, x2, y, z, red, green, blue, alpha);
        line(buffer, x2, y, z, x2, y, z2, red, green, blue, alpha);
        line(buffer, x2, y, z2, x, y, z2, red, green, blue, alpha);
        line(buffer, x, y, z2, x, y, z, red, green, blue, alpha);

        line(buffer, x, y2, z, x2, y2, z, red, green, blue, alpha);
        line(buffer, x2, y2, z, x2, y2, z2, red, green, blue, alpha);
        line(buffer, x2, y2, z2, x, y2, z2, red, green, blue, alpha);
        line(buffer, x, y2, z2, x, y2, z, red, green, blue, alpha);

        line(buffer, x, y, z, x, y2, z, red, green, blue, alpha);
        line(buffer, x2, y, z, x2, y2, z, red, green, blue, alpha);
        line(buffer, x2, y, z2, x2, y2, z2, red, green, blue, alpha);
        line(buffer, x, y, z2, x, y2, z2, red, green, blue, alpha);
    }

    private static void line(BufferBuilder buffer, double x1, double y1, double z1,
                             double x2, double y2, double z2,
                             float red, float green, float blue, float alpha) {
        vertex(buffer, x1, y1, z1, red, green, blue, alpha);
        vertex(buffer, x2, y2, z2, red, green, blue, alpha);
    }

    private static void vertex(BufferBuilder buffer, double x, double y, double z,
                               float red, float green, float blue, float alpha) {
        buffer.pos(x, y, z).color(red, green, blue, alpha).endVertex();
    }

    private DeviceAreaBoxes() {
    }
}
