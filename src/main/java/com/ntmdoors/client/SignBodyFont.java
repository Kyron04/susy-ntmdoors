// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.sign.SafetySignTemplate;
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
 * pixels (the 260x200 printed-face space), shared by the world renderer and editor preview.
 * The used lines are centred vertically as a group, and an optional per-sign scale enlarges the
 * glyphs and line pitch up to the template's safe body area (never overflowing it).</p>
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
    /** Minimum clearance kept between the scaled line block and the body panel's edges. */
    private static final float SAFE_PADDING = 2F;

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

    /** Width of one line at 100% in logical face pixels, before any fit condensing. */
    public static float measureLine(String line) {
        if (line == null || line.isEmpty() || !isAvailable()) return 0F;
        return measure(line, metrics);
    }

    /**
     * Fitted text scale for the current lines, as a whole percentage. Equals the requested preset
     * unless the used-line block is too tall for the template body; with no visible glyphs it
     * returns the requested preset.
     */
    public static int effectiveScalePercent(String[] lines, SafetySignTemplate template,
                                            int scalePercent) {
        int normalized = SafetySignText.normalizeTextScale(scalePercent);
        if (lines == null || template == null || !isAvailable()) return normalized;
        Metrics m = metrics;
        int firstLine = firstUsedLine(lines, m);
        if (firstLine < 0) return normalized;
        int lastLine = lastUsedLine(lines, m, firstLine);
        return Math.round(fitScale(firstLine, lastLine, template, m, normalized) * 100F);
    }

    /**
     * Draws the non-empty body lines centred on the current origin using the current GL matrix.
     * X runs right, Y runs down and all glyph geometry is in logical face pixels. The caller sets
     * blending, texture and lighting state.
     *
     * @param lines four sanitized body lines
     * @param rgb text colour as {@code 0xRRGGBB}
     * @param template supplies the body-panel height used to auto-fit enlarged text
     * @param scalePercent requested text scale preset (100, 115, 130 or 150)
     * @return whether at least one visible glyph was drawn
     */
    public static boolean drawLines(String[] lines, int rgb, SafetySignTemplate template,
                                    int scalePercent) {
        if (lines == null || template == null || !isAvailable()) return false;
        Metrics m = metrics;
        int firstLine = firstUsedLine(lines, m);
        if (firstLine < 0) return false;
        int lastLine = lastUsedLine(lines, m, firstLine);
        float baseBlockHeight = m.ascent + (lastLine - firstLine) * m.linePitch + m.descent;
        float scale = fitScale(firstLine, lastLine, template, m, scalePercent);
        float blockTop = -baseBlockHeight * scale * 0.5F;

        Minecraft.getMinecraft().getTextureManager().bindTexture(TEXTURE);
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;
        int previousEnvMode = GL11.glGetTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE);
        if (previousEnvMode != GL11.GL_MODULATE) {
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);
        }

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        boolean any = false;
        for (int lineIndex = firstLine; lineIndex <= lastLine; lineIndex++) {
            String line = lines[lineIndex];
            if (!lineHasGlyphs(line, m)) continue;
            float width = measure(line, m);
            float scaledWidth = width * scale;
            float fit = scaledWidth > m.maxLineWidth ? m.maxLineWidth / scaledWidth : 1F;
            float cellScaleX = scale * fit;
            float baseline = blockTop
                    + (m.ascent + (lineIndex - firstLine) * m.linePitch) * scale;
            float cellTop = baseline - m.baseline * scale;
            float cellBottom = cellTop + m.cell * scale;
            float pen = -width * 0.5F;
            for (int i = 0; i < line.length(); i++) {
                char c = line.charAt(i);
                int index = c - FIRST_CHAR;
                if (index < 0 || index >= m.advances.length) continue;
                float advance = m.advances[index];
                if (c != SPACE && advance > 0F) {
                    if (!any) {
                        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
                    }
                    int column = index % m.columns;
                    int row = index / m.columns;
                    float x0 = (pen - m.padding) * cellScaleX;
                    float x1 = x0 + m.cell * cellScaleX;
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
        if (previousEnvMode != GL11.GL_MODULATE) {
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, previousEnvMode);
        }
        return any;
    }

    private static int firstUsedLine(String[] lines, Metrics m) {
        int limit = Math.min(SafetySignText.MAX_LINE_COUNT, lines.length);
        for (int i = 0; i < limit; i++) {
            if (lineHasGlyphs(lines[i], m)) return i;
        }
        return -1;
    }

    private static int lastUsedLine(String[] lines, Metrics m, int firstLine) {
        int limit = Math.min(SafetySignText.MAX_LINE_COUNT, lines.length);
        for (int i = limit - 1; i > firstLine; i--) {
            if (lineHasGlyphs(lines[i], m)) return i;
        }
        return firstLine;
    }

    private static float fitScale(int firstLine, int lastLine, SafetySignTemplate template,
                                  Metrics m, int scalePercent) {
        float requestedScale = SafetySignText.normalizeTextScale(scalePercent) / 100F;
        float baseBlockHeight = m.ascent + (lastLine - firstLine) * m.linePitch + m.descent;
        float usableHeight = Math.max(1F,
                template.getBodyHeightPixels() - 2F * SAFE_PADDING);
        return Math.min(requestedScale, usableHeight / baseBlockHeight);
    }

    private static boolean lineHasGlyphs(String line, Metrics m) {
        if (line == null || line.isEmpty()) return false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            int index = c - FIRST_CHAR;
            if (c != SPACE && index >= 0 && index < m.advances.length
                    && m.advances[index] > 0F) {
                return true;
            }
        }
        return false;
    }

    /**
     * Glyph vertices carry an explicit local +Z normal. The world renderer turns the text plane
     * 180 degrees around Y, so a missing normal leaves the glyphs inheriting the printed face's -Z
     * normal and transforming it to the opposite direction. Shader packs would then light the
     * writing as a back face (ambient only), turning white glyphs grey; local +Z maps to the same
     * world normal as the face and its white border.
     */
    private static void vertex(BufferBuilder buffer, float x, float y, float u, float v,
                               int red, int green, int blue) {
        buffer.pos(x, y, 0D).tex(u, v).color(red, green, blue, 255).normal(0F, 0F, 1F).endVertex();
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
