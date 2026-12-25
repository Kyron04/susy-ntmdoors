// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.sign;

/**
 * Shared geometry and texture layout for the flat wall-mounted safety sign. The runtime OBJ face,
 * collision box, world renderer and editor preview all derive their dimensions from these values.
 *
 * <p>Model space: one block is 1.0, the cell centre is (0, 0.5, 0), and the NORTH-authored sign
 * has its mounting face toward +Z. The printed face texture is 260x200 texels, mapped to a
 * 13 x 9.75 model-pixel flat face with no separate frame. The single face quad sits only 0.0005
 * block (0.008 model pixel) off the wall so it reads as flush; the renderer adds a polygon depth
 * offset to keep it from z-fighting without a visible gap.</p>
 */
public final class SafetySignLayout {

    public static final float BLOCK_PIXEL = 1F / 16F;

    /** Flat printed face width (13 model pixels). */
    public static final float PANEL_WIDTH = 13F * BLOCK_PIXEL;
    /** Flat printed face height (9.75 model pixels, giving the 4:3 face texture exact proportions). */
    public static final float PANEL_HEIGHT = 9.75F * BLOCK_PIXEL;

    public static final float PLATE_WIDTH = PANEL_WIDTH;
    public static final float PLATE_HEIGHT = PANEL_HEIGHT;
    public static final float PLATE_BOTTOM = 0.5F - PLATE_HEIGHT * 0.5F;
    public static final float PLATE_TOP = 0.5F + PLATE_HEIGHT * 0.5F;

    /** Mounting plane against the wall (cell max Z for a NORTH-facing sign). */
    public static final float WALL_Z = 0.5F;
    /** How far the flat face sits off the wall (0.0005 block = 0.008 model pixel, effectively flush). */
    public static final float SURFACE_OFFSET = 0.0005F;
    /** Plane of the printed face; the only geometry in the runtime OBJ. */
    public static final float FACE_Z = WALL_Z - SURFACE_OFFSET;
    /** Slight offset toward the viewer so player text never z-fights with the face texture. */
    public static final float TEXT_Z = FACE_Z - 0.0008F;

    /** Printed face texture dimensions in texels. */
    public static final int TEXTURE_WIDTH = 260;
    public static final int TEXTURE_HEIGHT = 200;
    /** Face texture V coordinate of the body text centre (130 of 200 texels from the top). */
    public static final float BODY_CENTER_V = 130F / TEXTURE_HEIGHT;
    /** Model-space Y of the body text centre. */
    public static final float TEXT_CENTER_Y = PLATE_TOP - BODY_CENTER_V * PLATE_HEIGHT;

    /** Converts the face font scale into editor-preview pixels for a given preview face width. */
    public static float previewFontScale(float faceWidthPixels) {
        return faceWidthPixels * SafetySignText.RENDER_SCALE / PANEL_WIDTH;
    }

    private SafetySignLayout() {
    }
}
