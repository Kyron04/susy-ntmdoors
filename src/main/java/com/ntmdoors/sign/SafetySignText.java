// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.sign;

import java.util.Arrays;

/**
 * Shared limits for safety sign bodies. Header-bearing signs have four fixed lines and headerless
 * colour signs have six and the room plaque has two (up to {@link #MAX_LINE_COUNT}), each at most
 * sixteen printable ASCII characters. Minecraft formatting codes, control characters and anything outside the packaged
 * Open Sans Bold glyph atlas are stripped so player text always keeps the template's approved
 * contrast colour and renders with a known glyph. The optional per-sign text scale is stored as a
 * percentage snapped to the supported presets.
 */
public final class SafetySignText {

    /** Maximum editable lines across all templates (six on the headerless colour signs). */
    public static final int MAX_LINE_COUNT = 6;
    public static final int MAX_LINE_LENGTH = 16;

    public static final int DEFAULT_TEXT_SCALE = 100;
    public static final int MIN_TEXT_SCALE = 100;
    public static final int MAX_TEXT_SCALE = 150;
    private static final int[] TEXT_SCALE_PRESETS = {100, 115, 130, 150};

    private SafetySignText() {
    }

    /** Snaps a stored or received text scale percentage to one of the supported presets. */
    public static int normalizeTextScale(int raw) {
        if (raw <= MIN_TEXT_SCALE) return MIN_TEXT_SCALE;
        if (raw >= MAX_TEXT_SCALE) return MAX_TEXT_SCALE;
        int best = TEXT_SCALE_PRESETS[0];
        int bestDistance = Integer.MAX_VALUE;
        for (int preset : TEXT_SCALE_PRESETS) {
            int distance = Math.abs(raw - preset);
            if (distance < bestDistance) {
                best = preset;
                bestDistance = distance;
            }
        }
        return best;
    }

    /** Next text scale preset after {@code current}, wrapping back to 100%. */
    public static int nextTextScale(int current) {
        int normalized = normalizeTextScale(current);
        for (int preset : TEXT_SCALE_PRESETS) {
            if (preset > normalized) return preset;
        }
        return MIN_TEXT_SCALE;
    }

    /** Returns a fresh blank array with the maximum line count used by storage and packets. */
    public static String[] emptyLines() {
        return emptyLines(MAX_LINE_COUNT);
    }

    /** Returns a fresh blank array with the requested line count, clamped to the supported range. */
    public static String[] emptyLines(int lineCount) {
        int count = Math.max(1, Math.min(MAX_LINE_COUNT, lineCount));
        String[] lines = new String[count];
        Arrays.fill(lines, "");
        return lines;
    }

    /** Keeps printable ASCII only and limits the line to the body width. */
    public static String sanitizeLine(String raw) {
        if (raw == null) return "";
        StringBuilder out = new StringBuilder(MAX_LINE_LENGTH);
        for (int i = 0; i < raw.length() && out.length() < MAX_LINE_LENGTH; i++) {
            char c = raw.charAt(i);
            if (c < 32 || c > 126) continue;
            out.append(c);
        }
        return out.toString();
    }

    /** Always returns a fresh maximum-line array, padded with blanks. */
    public static String[] sanitizeLines(String[] raw) {
        return sanitizeLines(raw, MAX_LINE_COUNT);
    }

    /** Returns a fresh array of {@code lineCount} sanitized lines, padded with blanks. */
    public static String[] sanitizeLines(String[] raw, int lineCount) {
        String[] clean = emptyLines(lineCount);
        if (raw != null) {
            for (int i = 0; i < clean.length && i < raw.length; i++) {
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
}
