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
 * offset to keep it from z-fighting without a visible gap. The back is a single flat quad at
 * {@link #BACK_Z} showing only the template or skin's primary body colour silhouette. Standing
 * signs reuse the same flat face near the top of the cell, translated by
 * {@link #STANDING_SHIFT_Y}/{@link #STANDING_SHIFT_Z}, on a 1x1-pixel oak wooden post rising from
 * the floor.</p>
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
    /**
     * Plane of the plain primary-colour back face, half the plate thickness behind the printed face
     * (still just clear of the wall, fence or post support surface).
     */
    public static final float BACK_Z = FACE_Z + SURFACE_OFFSET * 0.5F;
    /**
     * Slight offset toward the viewer so player text never z-fights with the face texture. The
     * world renderer also gives text a stronger polygon offset than the face for distant views.
     */
    public static final float TEXT_Z = FACE_Z - 0.0008F;

    /** Standing post-mounted layout (NORTH-authored model space, cell centre at x/z 0, y 0..1). */
    public static final float STANDING_PLATE_TOP = 15.5F * BLOCK_PIXEL;
    public static final float STANDING_PLATE_BOTTOM = STANDING_PLATE_TOP - PLATE_HEIGHT;
    /** Small oak wooden post cross-section (1 model pixel square). */
    public static final float POST_WIDTH = 1F * BLOCK_PIXEL;
    /** Post height; its top rises a little way behind the plate for support. */
    public static final float POST_TOP = 10F * BLOCK_PIXEL;
    /** Front face of the post / back of the standing plate (toward -Z for NORTH). */
    public static final float STANDING_FRONT_Z = -POST_WIDTH * 0.5F;
    /** Printed face plane of a standing plate. */
    public static final float STANDING_FACE_Z = STANDING_FRONT_Z - SURFACE_OFFSET;
    /** Renderer translation from the wall-authored OBJ face/text to the standing plate plane. */
    public static final float STANDING_SHIFT_Y =
            (STANDING_PLATE_TOP + STANDING_PLATE_BOTTOM) * 0.5F - 0.5F;
    public static final float STANDING_SHIFT_Z = STANDING_FACE_Z - FACE_Z;

    /** Printed face texture dimensions in texels. */
    public static final int TEXTURE_WIDTH = 260;
    public static final int TEXTURE_HEIGHT = 200;

    /** World size of one logical face pixel (one texel of the 260x200 printed face). */
    public static final float FACE_TEXEL_WORLD_SIZE = PANEL_WIDTH / TEXTURE_WIDTH;

    private SafetySignLayout() {
    }
}
