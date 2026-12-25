// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.sign;

/**
 * Shared geometry and texture layout for the wall-mounted safety sign. The runtime OBJ model,
 * collision box, world renderer and editor preview all derive their dimensions from these values.
 *
 * <p>Model space: one block is 1.0, the cell centre is (0, 0.5, 0), and the NORTH-authored plate
 * has its mounting face toward +Z. The printed face texture is 260x200 texels, mapped to a
 * 13 x 9.75 model-pixel panel inside a half-pixel steel frame.</p>
 */
public final class SafetySignLayout {

    public static final float BLOCK_PIXEL = 1F / 16F;

    /** Printed panel width (13 model pixels). */
    public static final float PANEL_WIDTH = 13F * BLOCK_PIXEL;
    /** Printed panel height (9.75 model pixels, giving the 4:3 face texture exact proportions). */
    public static final float PANEL_HEIGHT = 9.75F * BLOCK_PIXEL;
    /** Raised metal frame width around the printed panel, in model pixels. */
    public static final float FRAME_BORDER = 0.5F * BLOCK_PIXEL;

    public static final float PLATE_WIDTH = PANEL_WIDTH + 2F * FRAME_BORDER;
    public static final float PLATE_HEIGHT = PANEL_HEIGHT + 2F * FRAME_BORDER;
    public static final float PLATE_BOTTOM = 0.5F - PLATE_HEIGHT * 0.5F;
    public static final float PLATE_TOP = 0.5F + PLATE_HEIGHT * 0.5F;
    public static final float PANEL_TOP = PLATE_TOP - FRAME_BORDER;

    /** Mounting plane against the wall (cell max Z for a NORTH-facing sign). */
    public static final float WALL_Z = 0.5F;
    /** Front of the outer steel frame lip. */
    public static final float LIP_Z = WALL_Z - 1.25F * BLOCK_PIXEL;
    /** Front of the steel backing slab; the printed face is recessed behind the lip. */
    public static final float BASE_Z = WALL_Z - 0.9F * BLOCK_PIXEL;
    /** Plane of the printed face. */
    public static final float FACE_Z = WALL_Z - 1.05F * BLOCK_PIXEL;
    /** Slight offset toward the viewer so player text never z-fights with the face texture. */
    public static final float TEXT_Z = FACE_Z - 0.001F;

    /** Printed face texture dimensions in texels. */
    public static final int TEXTURE_WIDTH = 260;
    public static final int TEXTURE_HEIGHT = 200;
    /** Face texture V coordinate of the body text centre (130 of 200 texels from the top). */
    public static final float BODY_CENTER_V = 130F / TEXTURE_HEIGHT;
    /** Model-space Y of the body text centre. */
    public static final float TEXT_CENTER_Y = PANEL_TOP - BODY_CENTER_V * PANEL_HEIGHT;

    /** Converts the face font scale into editor-preview pixels for a given preview face width. */
    public static float previewFontScale(float faceWidthPixels) {
        return faceWidthPixels * SafetySignText.RENDER_SCALE / PANEL_WIDTH;
    }

    private SafetySignLayout() {
    }
}
