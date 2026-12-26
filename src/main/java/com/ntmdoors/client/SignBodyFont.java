// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.sign.SafetySignText;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.opengl.GL11;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Open Sans Bold body-text renderer for safety signs.
 *
 * <p>Body text is drawn from a packaged white alpha glyph atlas ({@code body_font.png}) with
 * metrics in {@code body_font.txt}, so signs use the same smooth bold lettering as the printed
 * header instead of Minecraft's pixel font. The atlas covers printable ASCII 32..126; text is
 * sanitized to that range before it reaches the tile entity. All coordinates are logical face
 * pixels (the 260x200 printed-face space), shared by the world renderer and editor preview.</p>
 */
@SideOnly(Side.CLIENT)
public final class SignBodyFont {

    public static final ResourceLocation TEXTURE = new ResourceLocation(NTMDoors.MODID,
            "textures/models/doors/safety_sign/body_font.png");
    public static final ResourceLocation METRICS = new ResourceLocation(NTMDoors.MODID,
            "textures/models/doors/safety_sign/body_font.txt");

    private static final int FIRST_CHAR = 32;
    private static final int GLYPH_COUNT = 95;
    private static final int SPACE = 32;

    private static Metrics metrics;
    private static boolean loadFailed;

    private SignBodyFont() {
    }

    /** Drops cached metrics so the next draw reloads them after a resource reload. */
    public static void clear() {
        metrics = null;
        loadFailed = false;
    }

    /** Loads and validates the packaged metrics once; returns whether body text can be drawn. */
    public static boolean isAvailable() {
        if (metrics != null) return true;
        if (loadFailed) return false;
        try {
            metrics = loadMetrics();
            return true;
        } catch (Exception ex) {
            loadFailed = true;
            NTMDoors.LOGGER.warn("Could not load safety sign body font metrics {} ({})",
                    METRICS, ex.toString());
            return false;
        }
    }

    /** Width of one line in logical face pixels, before any fit condensing. */
    public static float measureLine(String line) {
        if (line == null || line.isEmpty() || !isAvailable()) return 0F;
        return measure(line, metrics);
    }

    /**
     * Draws the four body lines centred on the current origin using the current GL matrix.
     * X runs right, Y runs down and all glyph geometry is in logical face pixels. The caller sets
     * blending, texture and lighting state.
     *
     * @param lines four sanitized body lines
     * @param rgb text colour as {@code 0xRRGGBB}
     * @return whether at least one visible glyph was drawn
     */
    public static boolean drawLines(String[] lines, int rgb) {
        if (lines == null || !isAvailable()) return false;
        Metrics m = metrics;
        Minecraft.getMinecraft().getTextureManager().bindTexture(TEXTURE);
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        boolean any = false;
        float blockHeight = m.ascent + (SafetySignText.LINE_COUNT - 1) * m.linePitch + m.descent;
        float firstBaseline = -blockHeight * 0.5F + m.ascent;
        for (int lineIndex = 0; lineIndex < SafetySignText.LINE_COUNT && lineIndex < lines.length;
             lineIndex++) {
            String line = lines[lineIndex];
            if (line == null || line.isEmpty()) continue;
            float width = measure(line, m);
            if (width <= 0F) continue;
            float fit = width > m.maxLineWidth ? m.maxLineWidth / width : 1F;
            float cellTop = firstBaseline + lineIndex * m.linePitch - m.baseline;
            float cellBottom = cellTop + m.cell;
            float pen = -width * 0.5F;
            for (int i = 0; i < line.length(); i++) {
                char c = line.charAt(i);
                int index = c - FIRST_CHAR;
                if (index < 0 || index >= m.advances.length) continue;
                float advance = m.advances[index];
                if (c != SPACE && advance > 0F) {
                    if (!any) {
                        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
                    }
                    int column = index % m.columns;
                    int row = index / m.columns;
                    float x0 = (pen - m.padding) * fit;
                    float x1 = x0 + m.cell * fit;
                    float u0 = (column * m.cell) / (float) m.atlasWidth;
                    float u1 = ((column + 1) * m.cell) / (float) m.atlasWidth;
                    float v0 = (row * m.cell) / (float) m.atlasHeight;
                    float v1 = v0 + m.cell / (float) m.atlasHeight;
                    vertex(buffer, x0, cellTop, u0, v0, red, green, blue);
                    vertex(buffer, x0, cellBottom, u0, v1, red, green, blue);
                    vertex(buffer, x1, cellBottom, u1, v1, red, green, blue);
                    vertex(buffer, x1, cellTop, u1, v0, red, green, blue);
                    any = true;
                }
                pen += advance;
            }
        }
        if (any) tessellator.draw();
        return any;
    }

    private static void vertex(BufferBuilder buffer, float x, float y, float u, float v,
                               int red, int green, int blue) {
        buffer.pos(x, y, 0D).tex(u, v).color(red, green, blue, 255).endVertex();
    }

    private static float measure(String line, Metrics m) {
        float width = 0F;
        for (int i = 0; i < line.length(); i++) {
            int index = line.charAt(i) - FIRST_CHAR;
            if (index >= 0 && index < m.advances.length) width += m.advances[index];
        }
        return width;
    }

    private static Metrics loadMetrics() throws Exception {
        int atlasWidth = -1;
        int atlasHeight = -1;
        int cell = -1;
        int columns = -1;
        int firstChar = -1;
        int count = -1;
        float padding = -1F;
        float baseline = -1F;
        float ascent = -1F;
        float descent = -1F;
        float linePitch = -1F;
        float maxLineWidth = -1F;
        float[] advances = new float[GLYPH_COUNT];
        boolean[] seen = new boolean[GLYPH_COUNT];

        try (IResource resource = Minecraft.getMinecraft().getResourceManager()
                .getResource(METRICS);
             BufferedReader reader = new BufferedReader(new InputStreamReader(
                     resource.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] parts = line.split("\\s+");
                switch (parts[0]) {
                    case "atlas":
                        atlasWidth = requireInt(parts, 1);
                        atlasHeight = requireInt(parts, 2);
                        break;
                    case "cell":
                        cell = requireInt(parts, 1);
                        break;
                    case "columns":
                        columns = requireInt(parts, 1);
                        break;
                    case "first":
                        firstChar = requireInt(parts, 1);
                        break;
                    case "count":
                        count = requireInt(parts, 1);
                        break;
                    case "padding":
                        padding = requireFloat(parts, 1);
                        break;
                    case "baseline":
                        baseline = requireFloat(parts, 1);
                        break;
                    case "ascent":
                        ascent = requireFloat(parts, 1);
                        break;
                    case "descent":
                        descent = requireFloat(parts, 1);
                        break;
                    case "linePitch":
                        linePitch = requireFloat(parts, 1);
                        break;
                    case "maxLineWidth":
                        maxLineWidth = requireFloat(parts, 1);
                        break;
                    case "advance":
                        int code = requireInt(parts, 1);
                        int milli = requireInt(parts, 2);
                        if (code < FIRST_CHAR || code >= FIRST_CHAR + GLYPH_COUNT) {
                            throw new IllegalArgumentException("Advance out of range: " + code);
                        }
                        if (milli < 0) {
                            throw new IllegalArgumentException("Negative advance: " + code);
                        }
                        int index = code - FIRST_CHAR;
                        if (seen[index]) {
                            throw new IllegalArgumentException("Duplicate advance: " + code);
                        }
                        advances[index] = milli / 1000F;
                        seen[index] = true;
                        break;
                    default:
                        throw new IllegalArgumentException("Unknown metrics key: " + parts[0]);
                }
            }
        }

        if (atlasWidth <= 0 || atlasHeight <= 0 || cell <= 0 || columns <= 0
                || firstChar != FIRST_CHAR || count != GLYPH_COUNT
                || !(padding >= 0F) || !(baseline >= 0F) || !(ascent >= 0F)
                || !(descent >= 0F) || !(linePitch > 0F) || !(maxLineWidth > 0F)
                || columns * cell > atlasWidth
                || ((count + columns - 1) / columns) * cell > atlasHeight) {
            throw new IllegalArgumentException("Incomplete or inconsistent metrics header");
        }
        for (int i = 0; i < GLYPH_COUNT; i++) {
            if (!seen[i]) {
                throw new IllegalArgumentException("Missing advance for " + (FIRST_CHAR + i));
            }
        }
        return new Metrics(atlasWidth, atlasHeight, cell, columns, padding, baseline, ascent,
                descent, linePitch, maxLineWidth, advances);
    }

    private static int requireInt(String[] parts, int index) {
        if (parts.length <= index) {
            throw new IllegalArgumentException("Missing value for " + parts[0]);
        }
        return Integer.parseInt(parts[index]);
    }

    private static float requireFloat(String[] parts, int index) {
        if (parts.length <= index) {
            throw new IllegalArgumentException("Missing value for " + parts[0]);
        }
        return Float.parseFloat(parts[index]);
    }

    private static final class Metrics {
        final int atlasWidth;
        final int atlasHeight;
        final int cell;
        final int columns;
        final float padding;
        final float baseline;
        final float ascent;
        final float descent;
        final float linePitch;
        final float maxLineWidth;
        final float[] advances;

        Metrics(int atlasWidth, int atlasHeight, int cell, int columns, float padding,
                float baseline, float ascent, float descent, float linePitch,
                float maxLineWidth, float[] advances) {
            this.atlasWidth = atlasWidth;
            this.atlasHeight = atlasHeight;
            this.cell = cell;
            this.columns = columns;
            this.padding = padding;
            this.baseline = baseline;
            this.ascent = ascent;
            this.descent = descent;
            this.linePitch = linePitch;
            this.maxLineWidth = maxLineWidth;
            this.advances = advances;
        }
    }
}
