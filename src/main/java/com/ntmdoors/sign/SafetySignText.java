// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.sign;

import java.util.Arrays;

/**
 * Shared limits and text layout for safety sign bodies. The body has four fixed lines of at most
 * sixteen characters each. Minecraft formatting codes are stripped so player text always keeps the
 * template's approved contrast colour.
 */
public final class SafetySignText {

    public static final int LINE_COUNT = 4;
    public static final int MAX_LINE_LENGTH = 16;

    /** One Minecraft font pixel in blocks at the sign's native render scale. */
    public static final float RENDER_SCALE = 1F / 144F;
    /** Font-pixel line pitch used by both the world renderer and the editor preview. */
    public static final int LINE_PITCH = 12;
    /** Top of the first line relative to the body centre, in font pixels. */
    public static final int FIRST_LINE_Y = -22;
    /** Lines wider than this many font pixels are condensed to fit the body panel. */
    public static final float MAX_LINE_WIDTH = 104F;

    private SafetySignText() {
    }

    public static String[] emptyLines() {
        String[] lines = new String[LINE_COUNT];
        Arrays.fill(lines, "");
        return lines;
    }

    /** Removes formatting codes and control characters and limits the line to the body width. */
    public static String sanitizeLine(String raw) {
        if (raw == null) return "";
        StringBuilder out = new StringBuilder(MAX_LINE_LENGTH);
        for (int i = 0; i < raw.length() && out.length() < MAX_LINE_LENGTH; i++) {
            char c = raw.charAt(i);
            if (c == '\u00A7' || c < 32 || c == 127) continue;
            out.append(c);
        }
        return out.toString();
    }

    /** Always returns a fresh four-line array, padded with blanks. */
    public static String[] sanitizeLines(String[] raw) {
        String[] clean = emptyLines();
        if (raw != null) {
            for (int i = 0; i < LINE_COUNT && i < raw.length; i++) {
                clean[i] = sanitizeLine(raw[i]);
            }
        }
        return clean;
    }

    public static boolean hasText(String[] lines) {
        if (lines == null) return false;
        for (String line : lines) {
            if (line != null && !line.isEmpty()) return true;
        }
        return false;
    }

    /** Y offset of one line's glyph top relative to the body centre, in font pixels. */
    public static int lineY(int line) {
        return FIRST_LINE_Y + line * LINE_PITCH;
    }
}
