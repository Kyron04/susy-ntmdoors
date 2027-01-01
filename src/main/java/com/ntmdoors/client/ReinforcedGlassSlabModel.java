// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockReinforcedGlassSlab;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.BlockPartFace;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ItemOverrideList;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.model.ModelRotation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.util.vector.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Dynamic baked model for Reinforced Glass Slab. Each slab is a full-height 16x16 glass panel,
 * 8 px thick, centered in the block, with its thickness axis given by FACING (north/south =
 * thickness along Z, east/west = thickness along X).
 *
 * <p>The model behaves like a fence network for slabs:
 * <ul>
 *   <li>the main panel draws its two broad glass faces, cropped to the opening inside the frame
 *       border so translucent glass never covers a frame face in the same plane;</li>
 *   <li>horizontal neighbours on the panel's in-plane ends connect seamlessly: the matching end
 *       post is hidden for any slab neighbour there, whether a coplanar run continues or a
 *       perpendicular neighbour's arm meets the panel;</li>
 *   <li>a slab neighbour on either thickness-axis side adds an 8 px-wide, full-height glass arm
 *       from that boundary to the main panel, with top/bottom rails, so perpendicular and
 *       offset-parallel slab pieces connect like fence arms;</li>
 *   <li>at a 90 degree corner (perpendicular thickness-axis arm with no slab on an in-plane
 *       side) the panel, glass and rails are trimmed back to the arm's outer face; the trimmed
 *       corner face stays glass-only (a glass end face aligned with the arm's broad glass face
 *       plus top/bottom rail caps, with no end post), so the two walls meet as a clean L without
 *       a half-block stub, T-junction look or black post rim on the corner;</li>
 *   <li>top/bottom rails, rail caps and arm rails are hidden when any slab sits directly
 *       above/below, whatever its thickness axis, and the glass faces extend to the block
 *       boundary there, so stacked corners and junctions (including one whose corner slab is
 *       rotated 90 degrees relative to the layer below) form one continuous glass wall without
 *       a border band at the stacking seam;</li>
 *   <li>four corner "inner corner" pieces fill the 1 px notch at concave corners of coplanar
 *       slab grids (both adjacent coplanar neighbours present, diagonal cell without any slab).
 *       Each piece is a pair of thin caps on the broad faces plus two full-depth reveal faces
 *       looking into the glass opening; the broad glass faces leave the 1 px notch open for the
 *       caps, and a diagonal cell occupied by a slab of any facing suppresses the filler and
 *       leaves the glass corner closed so rotated stacked corners sprout no seam caps;</li>
 *   <li>frame boxes keep the faces that look into the glass opening so the depth and back of
 *       the frame stay visible through the translucent panel; only faces hidden at block
 *       boundaries between connected pieces are omitted.</li>
 * </ul>
 * Texture coordinates are derived from each face's model-space bounds so cropped panels, arms
 * and reveal faces keep the 64x64 wire grid aligned across block and piece boundaries.
 * The connection mask is supplied through {@link BlockReinforcedGlassSlab#CONNECTIONS}; full
 * Reinforced Glass blocks never contribute to it.</p>
 */
@SideOnly(Side.CLIENT)
public final class ReinforcedGlassSlabModel implements IBakedModel {

    private static final ModelResourceLocation MODEL_LOCATION =
            new ModelResourceLocation(NTMDoors.MODID + ":reinforced_glass_slab", "normal");
    private static final ResourceLocation GLASS_TEXTURE =
            new ResourceLocation(NTMDoors.MODID, "blocks/bulletproof_glass");
    private static final ResourceLocation FRAME_TEXTURE =
            new ResourceLocation(NTMDoors.MODID, "blocks/bulletproof_glass_frame");
    private static final float FULL = 16.0F;
    private static final float PIXEL = 1.0F;
    private static final float THICK_MIN = 4.0F;
    private static final float THICK_MAX = 12.0F;
    private static final float GLASS_INSET = 0.01F;
    private static final float CORNER_CAP_DEPTH = 0.02F;
    private static final float GLASS_MIN = THICK_MIN + GLASS_INSET;
    private static final float GLASS_MAX = THICK_MAX - GLASS_INSET;
    /**
     * Arm glass and rails run between the cell boundary and the main panel's frame plane so
     * their projections never overlap the panel's end-post faces.
     */
    private static final float ARM_PANEL_FACE = THICK_MIN;
    private static final float ARM_PANEL_FACE_FAR = THICK_MAX;
    /** Smallest glass rectangle edge worth emitting, in model pixels. */
    private static final float MIN_QUAD_SIZE = 0.02F;
    /**
     * Any slab directly above/below: either the vertical-any bit or the coplanar bit marks a
     * vertical seam where horizontal rails, caps and arm rails must be hidden and the glass
     * must reach the block boundary (so stacked corners and junctions show no border band).
     */
    private static final int UP_BITS =
            BlockReinforcedGlassSlab.VERTICAL_UP | BlockReinforcedGlassSlab.COPLANAR_UP;
    private static final int DOWN_BITS =
            BlockReinforcedGlassSlab.VERTICAL_DOWN | BlockReinforcedGlassSlab.COPLANAR_DOWN;

    private final List<List<Part>> xThicknessParts;
    private final List<List<Part>> zThicknessParts;
    private final TextureAtlasSprite particle;

    private ReinforcedGlassSlabModel(TextureAtlasSprite frameSprite,
                                     TextureAtlasSprite glassSprite) {
        this.particle = glassSprite;
        this.xThicknessParts = newPartsBySide();
        this.zThicknessParts = newPartsBySide();
        FaceBakery bakery = new FaceBakery();
        buildXThicknessPanel(bakery, glassSprite, frameSprite, xThicknessParts);
        buildZThicknessPanel(bakery, glassSprite, frameSprite, zThicknessParts);
    }

    /** Replaces the placeholder baked model once textures are stitched. */
    public static void install(ModelBakeEvent event) {
        TextureAtlasSprite glass = ModelLoader.defaultTextureGetter().apply(GLASS_TEXTURE);
        TextureAtlasSprite frame = ModelLoader.defaultTextureGetter().apply(FRAME_TEXTURE);
        event.getModelRegistry().putObject(MODEL_LOCATION,
                new ReinforcedGlassSlabModel(frame, glass));
    }

    private static List<List<Part>> newPartsBySide() {
        List<List<Part>> parts = new ArrayList<List<Part>>(6);
        for (int side = 0; side < 6; side++) {
            parts.add(new ArrayList<Part>());
        }
        return parts;
    }

    /**
     * FACING east/west: thickness along X, panel plane spans Z (horizontal in-plane axis, NORTH
     * negative / SOUTH positive) and Y (DOWN/UP). Thickness-axis fence arms go WEST/EAST.
     */
    private static void buildXThicknessPanel(FaceBakery bakery, TextureAtlasSprite glass,
                                             TextureAtlasSprite frame,
                                             List<List<Part>> partsBySide) {
        int hasNorth = BlockReinforcedGlassSlab.HAS_NORTH;
        int hasSouth = BlockReinforcedGlassSlab.HAS_SOUTH;
        int coplanarNorth = BlockReinforcedGlassSlab.COPLANAR_NORTH;
        int coplanarSouth = BlockReinforcedGlassSlab.COPLANAR_SOUTH;
        int coplanarWest = BlockReinforcedGlassSlab.COPLANAR_WEST;
        int coplanarDown = BlockReinforcedGlassSlab.COPLANAR_DOWN;
        int coplanarUp = BlockReinforcedGlassSlab.COPLANAR_UP;

        Condition perpWest = all(BlockReinforcedGlassSlab.HAS_WEST, coplanarWest);
        Condition perpEast = all(BlockReinforcedGlassSlab.HAS_EAST, BlockReinforcedGlassSlab.COPLANAR_EAST);
        Condition armX = or(perpWest, perpEast);
        Condition trimNorth = and(all(0, hasNorth), armX);
        Condition trimSouth = and(all(0, hasSouth), armX);

        // Broad glass faces (west/east), cropped inside the frame border, the arm cross-section
        // and any concave corner notch.
        addBroadGlass(true, bakery, glass, partsBySide,
                hasNorth, coplanarNorth, BlockReinforcedGlassSlab.DIAGONAL_NEG_UP,
                BlockReinforcedGlassSlab.DIAGONAL_NEG_DOWN,
                hasSouth, coplanarSouth, BlockReinforcedGlassSlab.DIAGONAL_POS_UP,
                BlockReinforcedGlassSlab.DIAGONAL_POS_DOWN,
                coplanarDown, coplanarUp, DOWN_BITS, UP_BITS, trimNorth, trimSouth,
                perpWest, perpEast);

        // Main panel: trimmed on a north/south side with no slab neighbour when a perpendicular
        // west/east arm turns the wall through 90 degrees at that side's outer arm face.
        for (int north = 0; north < 2; north++) {
            for (int south = 0; south < 2; south++) {
                Condition cond = and(north == 1 ? trimNorth : not(trimNorth),
                        south == 1 ? trimSouth : not(trimSouth));
                float z1 = north == 1 ? THICK_MIN : 0.0F;
                float z2 = south == 1 ? THICK_MAX : FULL;
                // Top rail: broad faces, outer rim and inner face looking into the glass opening.
                addFrameSides(and(cond, all(0, UP_BITS)), bakery, frame, partsBySide,
                        THICK_MIN, FULL - PIXEL, z1, THICK_MAX, FULL, z2,
                        EnumFacing.WEST, EnumFacing.EAST, EnumFacing.UP, EnumFacing.DOWN);
                // Bottom rail.
                addFrameSides(and(cond, all(0, DOWN_BITS)), bakery, frame, partsBySide,
                        THICK_MIN, 0.0F, z1, THICK_MAX, PIXEL, z2,
                        EnumFacing.WEST, EnumFacing.EAST, EnumFacing.DOWN, EnumFacing.UP);
            }
        }

        // In-plane end posts (north/south): hidden when any slab neighbour connects there. At a
        // trimmed 90 degree corner the corner side stays glass only: a glass end face aligned
        // with the arm's broad glass face, plus top/bottom rail caps that wrap the frame border
        // around the corner only on an exposed top or bottom of a stack (no black post rim).
        Condition noNorth = all(0, hasNorth);
        Condition noSouth = all(0, hasSouth);
        addFrameSides(and(noNorth, not(trimNorth)), bakery, frame, partsBySide,
                THICK_MIN, 0.0F, 0.0F, THICK_MAX, FULL, PIXEL,
                EnumFacing.WEST, EnumFacing.EAST, EnumFacing.NORTH, EnumFacing.SOUTH);
        addFrameSides(and(noSouth, not(trimSouth)), bakery, frame, partsBySide,
                THICK_MIN, 0.0F, FULL - PIXEL, THICK_MAX, FULL, FULL,
                EnumFacing.WEST, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.NORTH);
        addGlassBands(trimNorth, bakery, glass, partsBySide, false, true,
                GLASS_MIN, GLASS_MAX, DOWN_BITS, UP_BITS);
        addFrameSides(and(trimNorth, all(0, UP_BITS)), bakery, frame, partsBySide,
                THICK_MIN, FULL - PIXEL, THICK_MIN, THICK_MAX, FULL, THICK_MAX, EnumFacing.NORTH);
        addFrameSides(and(trimNorth, all(0, DOWN_BITS)), bakery, frame, partsBySide,
                THICK_MIN, 0.0F, THICK_MIN, THICK_MAX, PIXEL, THICK_MAX, EnumFacing.NORTH);
        addGlassBands(trimSouth, bakery, glass, partsBySide, false, false,
                GLASS_MIN, GLASS_MAX, DOWN_BITS, UP_BITS);
        addFrameSides(and(trimSouth, all(0, UP_BITS)), bakery, frame, partsBySide,
                THICK_MIN, FULL - PIXEL, THICK_MIN, THICK_MAX, FULL, THICK_MAX, EnumFacing.SOUTH);
        addFrameSides(and(trimSouth, all(0, DOWN_BITS)), bakery, frame, partsBySide,
                THICK_MIN, 0.0F, THICK_MIN, THICK_MAX, PIXEL, THICK_MAX, EnumFacing.SOUTH);

        // Concave corner fillers: thin broad-face caps plus a full-depth reveal pair.
        addInnerCornerX(bakery, frame, partsBySide,
                coplanarNorth | coplanarUp, BlockReinforcedGlassSlab.DIAGONAL_NEG_UP,
                FULL - PIXEL, 0.0F, FULL, PIXEL, EnumFacing.SOUTH, EnumFacing.DOWN);
        addInnerCornerX(bakery, frame, partsBySide,
                coplanarSouth | coplanarUp, BlockReinforcedGlassSlab.DIAGONAL_POS_UP,
                FULL - PIXEL, FULL - PIXEL, FULL, FULL, EnumFacing.NORTH, EnumFacing.DOWN);
        addInnerCornerX(bakery, frame, partsBySide,
                coplanarNorth | coplanarDown, BlockReinforcedGlassSlab.DIAGONAL_NEG_DOWN,
                0.0F, 0.0F, PIXEL, PIXEL, EnumFacing.SOUTH, EnumFacing.UP);
        addInnerCornerX(bakery, frame, partsBySide,
                coplanarSouth | coplanarDown, BlockReinforcedGlassSlab.DIAGONAL_POS_DOWN,
                0.0F, FULL - PIXEL, PIXEL, FULL, EnumFacing.NORTH, EnumFacing.UP);

        // Fence arm WEST: x 0..4.01, z 4.01..11.99, broad glass faces north/south.
        addArmGlass(bakery, glass, partsBySide, BlockReinforcedGlassSlab.HAS_WEST, false,
                0.0F, ARM_PANEL_FACE, DOWN_BITS, UP_BITS);
        addArmRail(bakery, frame, partsBySide, BlockReinforcedGlassSlab.HAS_WEST, UP_BITS,
                0.0F, FULL - PIXEL, THICK_MIN, ARM_PANEL_FACE, FULL, THICK_MAX,
                EnumFacing.UP, EnumFacing.DOWN, EnumFacing.NORTH, EnumFacing.SOUTH);
        addArmRail(bakery, frame, partsBySide, BlockReinforcedGlassSlab.HAS_WEST, DOWN_BITS,
                0.0F, 0.0F, THICK_MIN, ARM_PANEL_FACE, PIXEL, THICK_MAX,
                EnumFacing.DOWN, EnumFacing.UP, EnumFacing.NORTH, EnumFacing.SOUTH);
        // Fence arm EAST: x 11.99..16, z 4.01..11.99, broad glass faces north/south.
        addArmGlass(bakery, glass, partsBySide, BlockReinforcedGlassSlab.HAS_EAST, false,
                ARM_PANEL_FACE_FAR, FULL, DOWN_BITS, UP_BITS);
        addArmRail(bakery, frame, partsBySide, BlockReinforcedGlassSlab.HAS_EAST, UP_BITS,
                ARM_PANEL_FACE_FAR, FULL - PIXEL, THICK_MIN, FULL, FULL, THICK_MAX,
                EnumFacing.UP, EnumFacing.DOWN, EnumFacing.NORTH, EnumFacing.SOUTH);
        addArmRail(bakery, frame, partsBySide, BlockReinforcedGlassSlab.HAS_EAST, DOWN_BITS,
                ARM_PANEL_FACE_FAR, 0.0F, THICK_MIN, FULL, PIXEL, THICK_MAX,
                EnumFacing.DOWN, EnumFacing.UP, EnumFacing.NORTH, EnumFacing.SOUTH);
    }

    /**
     * FACING north/south: thickness along Z, panel plane spans X (horizontal in-plane axis, WEST
     * negative / EAST positive) and Y (DOWN/UP). Thickness-axis fence arms go NORTH/SOUTH.
     */
    private static void buildZThicknessPanel(FaceBakery bakery, TextureAtlasSprite glass,
                                             TextureAtlasSprite frame,
                                             List<List<Part>> partsBySide) {
        int hasNorth = BlockReinforcedGlassSlab.HAS_NORTH;
        int hasSouth = BlockReinforcedGlassSlab.HAS_SOUTH;
        int hasWest = BlockReinforcedGlassSlab.HAS_WEST;
        int hasEast = BlockReinforcedGlassSlab.HAS_EAST;
        int coplanarNorth = BlockReinforcedGlassSlab.COPLANAR_NORTH;
        int coplanarSouth = BlockReinforcedGlassSlab.COPLANAR_SOUTH;
        int coplanarWest = BlockReinforcedGlassSlab.COPLANAR_WEST;
        int coplanarEast = BlockReinforcedGlassSlab.COPLANAR_EAST;
        int coplanarDown = BlockReinforcedGlassSlab.COPLANAR_DOWN;
        int coplanarUp = BlockReinforcedGlassSlab.COPLANAR_UP;

        Condition perpNorth = all(hasNorth, coplanarNorth);
        Condition perpSouth = all(hasSouth, coplanarSouth);
        Condition armZ = or(perpNorth, perpSouth);
        Condition trimWest = and(all(0, hasWest), armZ);
        Condition trimEast = and(all(0, hasEast), armZ);

        // Broad glass faces (north/south), cropped inside the frame border, the arm cross-section
        // and any concave corner notch.
        addBroadGlass(false, bakery, glass, partsBySide,
                hasWest, coplanarWest, BlockReinforcedGlassSlab.DIAGONAL_NEG_UP,
                BlockReinforcedGlassSlab.DIAGONAL_NEG_DOWN,
                hasEast, coplanarEast, BlockReinforcedGlassSlab.DIAGONAL_POS_UP,
                BlockReinforcedGlassSlab.DIAGONAL_POS_DOWN,
                coplanarDown, coplanarUp, DOWN_BITS, UP_BITS, trimWest, trimEast,
                perpNorth, perpSouth);

        // Main panel: trimmed on a west/east side with no slab neighbour when a perpendicular
        // north/south arm turns the wall through 90 degrees at that side's outer arm face.
        for (int west = 0; west < 2; west++) {
            for (int east = 0; east < 2; east++) {
                Condition cond = and(west == 1 ? trimWest : not(trimWest),
                        east == 1 ? trimEast : not(trimEast));
                float x1 = west == 1 ? THICK_MIN : 0.0F;
                float x2 = east == 1 ? THICK_MAX : FULL;
                // Top rail: broad faces, outer rim and inner face looking into the glass opening.
                addFrameSides(and(cond, all(0, UP_BITS)), bakery, frame, partsBySide,
                        x1, FULL - PIXEL, THICK_MIN, x2, FULL, THICK_MAX,
                        EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.UP, EnumFacing.DOWN);
                // Bottom rail.
                addFrameSides(and(cond, all(0, DOWN_BITS)), bakery, frame, partsBySide,
                        x1, 0.0F, THICK_MIN, x2, PIXEL, THICK_MAX,
                        EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.DOWN, EnumFacing.UP);
            }
        }

        // In-plane end posts (west/east): hidden when any slab neighbour connects there. At a
        // trimmed 90 degree corner the corner side stays glass only: a glass end face aligned
        // with the arm's broad glass face, plus top/bottom rail caps that wrap the frame border
        // around the corner only on an exposed top or bottom of a stack (no black post rim).
        Condition noWest = all(0, hasWest);
        Condition noEast = all(0, hasEast);
        addFrameSides(and(noWest, not(trimWest)), bakery, frame, partsBySide,
                0.0F, 0.0F, THICK_MIN, PIXEL, FULL, THICK_MAX,
                EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST);
        addFrameSides(and(noEast, not(trimEast)), bakery, frame, partsBySide,
                FULL - PIXEL, 0.0F, THICK_MIN, FULL, FULL, THICK_MAX,
                EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.EAST, EnumFacing.WEST);
        addGlassBands(trimWest, bakery, glass, partsBySide, true, true,
                GLASS_MIN, GLASS_MAX, DOWN_BITS, UP_BITS);
        addFrameSides(and(trimWest, all(0, UP_BITS)), bakery, frame, partsBySide,
                THICK_MIN, FULL - PIXEL, THICK_MIN, THICK_MAX, FULL, THICK_MAX, EnumFacing.WEST);
        addFrameSides(and(trimWest, all(0, DOWN_BITS)), bakery, frame, partsBySide,
                THICK_MIN, 0.0F, THICK_MIN, THICK_MAX, PIXEL, THICK_MAX, EnumFacing.WEST);
        addGlassBands(trimEast, bakery, glass, partsBySide, true, false,
                GLASS_MIN, GLASS_MAX, DOWN_BITS, UP_BITS);
        addFrameSides(and(trimEast, all(0, UP_BITS)), bakery, frame, partsBySide,
                THICK_MIN, FULL - PIXEL, THICK_MIN, THICK_MAX, FULL, THICK_MAX, EnumFacing.EAST);
        addFrameSides(and(trimEast, all(0, DOWN_BITS)), bakery, frame, partsBySide,
                THICK_MIN, 0.0F, THICK_MIN, THICK_MAX, PIXEL, THICK_MAX, EnumFacing.EAST);

        // Concave corner fillers: thin broad-face caps plus a full-depth reveal pair.
        addInnerCornerZ(bakery, frame, partsBySide,
                coplanarWest | coplanarUp, BlockReinforcedGlassSlab.DIAGONAL_NEG_UP,
                0.0F, FULL - PIXEL, PIXEL, FULL, EnumFacing.EAST, EnumFacing.DOWN);
        addInnerCornerZ(bakery, frame, partsBySide,
                coplanarEast | coplanarUp, BlockReinforcedGlassSlab.DIAGONAL_POS_UP,
                FULL - PIXEL, FULL - PIXEL, FULL, FULL, EnumFacing.WEST, EnumFacing.DOWN);
        addInnerCornerZ(bakery, frame, partsBySide,
                coplanarWest | coplanarDown, BlockReinforcedGlassSlab.DIAGONAL_NEG_DOWN,
                0.0F, 0.0F, PIXEL, PIXEL, EnumFacing.EAST, EnumFacing.UP);
        addInnerCornerZ(bakery, frame, partsBySide,
                coplanarEast | coplanarDown, BlockReinforcedGlassSlab.DIAGONAL_POS_DOWN,
                FULL - PIXEL, 0.0F, FULL, PIXEL, EnumFacing.WEST, EnumFacing.UP);

        // Fence arm NORTH: z 0..4.01, x 4.01..11.99, broad glass faces west/east.
        addArmGlass(bakery, glass, partsBySide, hasNorth, true,
                0.0F, ARM_PANEL_FACE, DOWN_BITS, UP_BITS);
        addArmRail(bakery, frame, partsBySide, hasNorth, UP_BITS,
                THICK_MIN, FULL - PIXEL, 0.0F, THICK_MAX, FULL, ARM_PANEL_FACE,
                EnumFacing.UP, EnumFacing.DOWN, EnumFacing.WEST, EnumFacing.EAST);
        addArmRail(bakery, frame, partsBySide, hasNorth, DOWN_BITS,
                THICK_MIN, 0.0F, 0.0F, THICK_MAX, PIXEL, ARM_PANEL_FACE,
                EnumFacing.DOWN, EnumFacing.UP, EnumFacing.WEST, EnumFacing.EAST);
        // Fence arm SOUTH: z 11.99..16, x 4.01..11.99, broad glass faces west/east.
        addArmGlass(bakery, glass, partsBySide, hasSouth, true,
                ARM_PANEL_FACE_FAR, FULL, DOWN_BITS, UP_BITS);
        addArmRail(bakery, frame, partsBySide, hasSouth, UP_BITS,
                THICK_MIN, FULL - PIXEL, ARM_PANEL_FACE_FAR, THICK_MAX, FULL, FULL,
                EnumFacing.UP, EnumFacing.DOWN, EnumFacing.WEST, EnumFacing.EAST);
        addArmRail(bakery, frame, partsBySide, hasSouth, DOWN_BITS,
                THICK_MIN, 0.0F, ARM_PANEL_FACE_FAR, THICK_MAX, PIXEL, FULL,
                EnumFacing.DOWN, EnumFacing.UP, EnumFacing.WEST, EnumFacing.EAST);
    }

    /**
     * Emits the two broad glass faces of a panel. {@code thicknessX} means the broad faces are
     * WEST/EAST and the in-plane horizontal axis is Z; otherwise the broad faces are NORTH/SOUTH
     * and the horizontal axis is X. The glass is cropped to the opening inside exposed frame
     * borders (1 px at end posts and top/bottom rails, 4 px at a trimmed corner), extends to the
     * block boundary where a slab neighbour hides the border (any slab above/below counts, with
     * either thickness axis, so stacked corners and junctions have no horizontal seam border),
     * cuts out a perpendicular arm's cross-section on the facing side and leaves concave-corner
     * notches open for filler caps.
     */
    private static void addBroadGlass(boolean thicknessX, FaceBakery bakery,
                                      TextureAtlasSprite glass, List<List<Part>> partsBySide,
                                      int hasNeg, int coplanarNeg, int diagNegUp, int diagNegDown,
                                      int hasPos, int coplanarPos, int diagPosUp, int diagPosDown,
                                      int coplanarDown, int coplanarUp, int verticalDownBits,
                                      int verticalUpBits, Condition trimNeg, Condition trimPos,
                                      Condition cutNegFace, Condition cutPosFace) {
        Condition negTrim = trimNeg;
        Condition negJoin = and(not(trimNeg), all(hasNeg, 0));
        Condition negPost = and(not(trimNeg), all(0, hasNeg));
        Condition posTrim = trimPos;
        Condition posJoin = and(not(trimPos), all(hasPos, 0));
        Condition posPost = and(not(trimPos), all(0, hasPos));
        Condition notchNegDown = all(coplanarNeg | coplanarDown, diagNegDown);
        Condition notchNegUp = all(coplanarNeg | coplanarUp, diagNegUp);
        Condition notchPosDown = all(coplanarPos | coplanarDown, diagPosDown);
        Condition notchPosUp = all(coplanarPos | coplanarUp, diagPosUp);
        for (int negFace = 0; negFace < 2; negFace++) {
            boolean negative = negFace == 0;
            addBroadGlassFace(negative ? cutNegFace : cutPosFace, bakery, glass, partsBySide,
                    thicknessX, negative, negTrim, negJoin, negPost, posTrim, posJoin, posPost,
                    verticalDownBits, verticalUpBits, notchNegDown, notchNegUp, notchPosDown,
                    notchPosUp);
        }
    }

    private static void addBroadGlassFace(Condition cut, FaceBakery bakery,
                                          TextureAtlasSprite glass, List<List<Part>> partsBySide,
                                          boolean thicknessX, boolean negative,
                                          Condition negTrim, Condition negJoin, Condition negPost,
                                          Condition posTrim, Condition posJoin, Condition posPost,
                                          int verticalDownBits, int verticalUpBits,
                                          Condition notchNegDown, Condition notchNegUp,
                                          Condition notchPosDown, Condition notchPosUp) {
        Condition[] hStartConds = { negTrim, negJoin, negPost };
        float[] hStarts = { THICK_MIN, 0.0F, PIXEL };
        Condition[] hEndConds = { posTrim, posJoin, posPost };
        float[] hEnds = { THICK_MAX, FULL, FULL - PIXEL };
        Condition noDown = all(0, verticalDownBits);
        Condition noUp = all(0, verticalUpBits);
        Condition[] vStartConds = { not(noDown), noDown };
        float[] vStarts = { 0.0F, PIXEL };
        Condition[] vEndConds = { not(noUp), noUp };
        float[] vEnds = { FULL, FULL - PIXEL };
        for (int si = 0; si < hStartConds.length; si++) {
            for (int ei = 0; ei < hEndConds.length; ei++) {
                float h1 = hStarts[si];
                float h2 = hEnds[ei];
                if (h2 - h1 <= MIN_QUAD_SIZE) {
                    continue;
                }
                for (int bi = 0; bi < vStartConds.length; bi++) {
                    for (int ti = 0; ti < vEndConds.length; ti++) {
                        float v1 = vStarts[bi];
                        float v2 = vEnds[ti];
                        if (v2 - v1 <= MIN_QUAD_SIZE) {
                            continue;
                        }
                        Condition base = and(and(hStartConds[si], hEndConds[ei]),
                                and(vStartConds[bi], vEndConds[ti]));
                        addGlassWithNotches(and(base, not(cut)), bakery, glass, partsBySide,
                                thicknessX, negative, h1, h2, v1, v2, -1.0F, -1.0F,
                                notchNegDown, notchNegUp, notchPosDown, notchPosUp);
                        addGlassWithNotches(and(base, cut), bakery, glass, partsBySide,
                                thicknessX, negative, h1, h2, v1, v2, GLASS_MIN, GLASS_MAX,
                                notchNegDown, notchNegUp, notchPosDown, notchPosUp);
                    }
                }
            }
        }
    }

    /**
     * Emits a broad glass rectangle as one or more columns, leaving an optional vertical cut
     * strip (the arm cross-section) and 1 px corner notches (concave filler caps) open.
     */
    private static void addGlassWithNotches(Condition condition, FaceBakery bakery,
                                            TextureAtlasSprite glass,
                                            List<List<Part>> partsBySide, boolean thicknessX,
                                            boolean negative, float h1, float h2, float v1,
                                            float v2, float cut1, float cut2,
                                            Condition notchNegDown, Condition notchNegUp,
                                            Condition notchPosDown, Condition notchPosUp) {
        float[] candidates;
        if (v1 < MIN_QUAD_SIZE || v2 > FULL - MIN_QUAD_SIZE) {
            // Corner notches are only possible where a coplanar neighbour extends the glass to
            // the cell corner, so the 1 px edge bands are only split out in stacked masks.
            candidates = new float[] { h1, h2, PIXEL, FULL - PIXEL, cut1, cut2 };
        } else {
            candidates = new float[] { h1, h2, cut1, cut2 };
        }
        float[] breaks = new float[candidates.length];
        int count = 0;
        for (float candidate : candidates) {
            if (candidate < h1 - 0.001F || candidate > h2 + 0.001F) {
                continue;
            }
            float value = Math.max(h1, Math.min(h2, candidate));
            boolean seen = false;
            for (int i = 0; i < count; i++) {
                if (Math.abs(breaks[i] - value) < 0.001F) {
                    seen = true;
                    break;
                }
            }
            if (!seen) {
                breaks[count++] = value;
            }
        }
        for (int i = 1; i < count; i++) {
            float key = breaks[i];
            int j = i - 1;
            while (j >= 0 && breaks[j] > key) {
                breaks[j + 1] = breaks[j];
                j--;
            }
            breaks[j + 1] = key;
        }
        boolean hasCut = cut2 > cut1 + MIN_QUAD_SIZE;
        for (int i = 0; i + 1 < count; i++) {
            float ha = breaks[i];
            float hb = breaks[i + 1];
            if (hb - ha <= MIN_QUAD_SIZE) {
                continue;
            }
            if (hasCut) {
                float mid = (ha + hb) * 0.5F;
                if (mid > cut1 && mid < cut2) {
                    continue;
                }
            }
            boolean lowEdge = h1 < MIN_QUAD_SIZE && hb <= PIXEL + MIN_QUAD_SIZE;
            boolean highEdge = h2 > FULL - MIN_QUAD_SIZE && ha >= FULL - PIXEL - MIN_QUAD_SIZE;
            if (!lowEdge && !highEdge) {
                addGlassRect(condition, bakery, glass, partsBySide, thicknessX, negative,
                        ha, v1, hb, v2);
                continue;
            }
            Condition bottomNotch = lowEdge ? notchNegDown : notchPosDown;
            Condition topNotch = lowEdge ? notchNegUp : notchPosUp;
            float innerBottom = Math.max(v1, PIXEL);
            float innerTop = Math.min(v2, FULL - PIXEL);
            if (innerTop - innerBottom > MIN_QUAD_SIZE) {
                addGlassRect(condition, bakery, glass, partsBySide, thicknessX, negative,
                        ha, innerBottom, hb, innerTop);
            }
            if (v1 < PIXEL - MIN_QUAD_SIZE) {
                addGlassRect(and(condition, not(bottomNotch)), bakery, glass, partsBySide,
                        thicknessX, negative, ha, v1, hb, Math.min(v2, PIXEL));
            }
            if (v2 > FULL - PIXEL + MIN_QUAD_SIZE) {
                addGlassRect(and(condition, not(topNotch)), bakery, glass, partsBySide,
                        thicknessX, negative, ha, Math.max(v1, FULL - PIXEL), hb, v2);
            }
        }
    }

    /**
     * Emits the glass end face of a trimmed 90 degree corner (or a full arm face) across its
     * horizontal span, with top/bottom bands that extend to the block boundary when a slab
     * continues the glass up/down (any facing axis), so no glass is drawn behind the rail caps
     * and no 1 px seam gap appears between stacked layers.
     */
    private static void addGlassBands(Condition condition, FaceBakery bakery,
                                      TextureAtlasSprite glass, List<List<Part>> partsBySide,
                                      boolean thicknessX, boolean negative, float h1, float h2,
                                      int verticalDownBits, int verticalUpBits) {
        addGlassRect(condition, bakery, glass, partsBySide, thicknessX, negative,
                h1, PIXEL, h2, FULL - PIXEL);
        addGlassRect(and(condition, not(all(0, verticalDownBits))), bakery, glass, partsBySide,
                thicknessX, negative, h1, 0.0F, h2, PIXEL);
        addGlassRect(and(condition, not(all(0, verticalUpBits))), bakery, glass, partsBySide,
                thicknessX, negative, h1, FULL - PIXEL, h2, FULL);
    }

    /** Glass side faces of a fence arm; active when the thickness-axis neighbour exists. */
    private static void addArmGlass(FaceBakery bakery, TextureAtlasSprite glass,
                                    List<List<Part>> partsBySide, int hasBit, boolean thicknessX,
                                    float h1, float h2, int verticalDownBits, int verticalUpBits) {
        Condition present = all(hasBit, 0);
        addGlassBands(present, bakery, glass, partsBySide, thicknessX, true,
                h1, h2, verticalDownBits, verticalUpBits);
        addGlassBands(present, bakery, glass, partsBySide, thicknessX, false,
                h1, h2, verticalDownBits, verticalUpBits);
    }

    private static void addGlassRect(Condition condition, FaceBakery bakery,
                                     TextureAtlasSprite glass, List<List<Part>> partsBySide,
                                     boolean thicknessX, boolean negative,
                                     float h1, float v1, float h2, float v2) {
        if (h2 - h1 <= MIN_QUAD_SIZE || v2 - v1 <= MIN_QUAD_SIZE) {
            return;
        }
        EnumFacing side;
        float x1;
        float y1;
        float z1;
        float x2;
        float y2;
        float z2;
        if (thicknessX) {
            side = negative ? EnumFacing.WEST : EnumFacing.EAST;
            x1 = GLASS_MIN;
            x2 = GLASS_MAX;
            y1 = v1;
            y2 = v2;
            z1 = h1;
            z2 = h2;
        } else {
            side = negative ? EnumFacing.NORTH : EnumFacing.SOUTH;
            x1 = h1;
            x2 = h2;
            y1 = v1;
            y2 = v2;
            z1 = GLASS_MIN;
            z2 = GLASS_MAX;
        }
        BakedQuad[] quads = new BakedQuad[6];
        quads[side.getIndex()] = makeQuad(bakery, glass, x1, y1, z1, x2, y2, z2, side);
        addPart(new Part(condition, quads), partsBySide);
    }

    private static void addArmRail(FaceBakery bakery, TextureAtlasSprite frame,
                                   List<List<Part>> partsBySide, int hasBit, int coplanarBit,
                                   float x1, float y1, float z1, float x2, float y2, float z2,
                                   EnumFacing... faces) {
        addFrameSides(hasBit, coplanarBit, bakery, frame, partsBySide, x1, y1, z1, x2, y2, z2,
                faces);
    }

    /**
     * X-thickness panel corner: two thin X face caps (outer and inner cap face only; the cap
     * edges on the block boundary are hidden by the coplanar neighbours and the opening edges
     * are covered by the full-depth reveal faces) plus two full-depth reveal faces.
     */
    private static void addInnerCornerX(FaceBakery bakery, TextureAtlasSprite frame,
                                        List<List<Part>> partsBySide, int requiredPresent,
                                        int diagonalAbsent, float y1, float z1, float y2,
                                        float z2, EnumFacing firstReveal,
                                        EnumFacing secondReveal) {
        addFrameSides(requiredPresent, diagonalAbsent, bakery, frame, partsBySide,
                THICK_MIN, y1, z1, THICK_MIN + CORNER_CAP_DEPTH, y2, z2,
                EnumFacing.WEST, EnumFacing.EAST);
        addFrameSides(requiredPresent, diagonalAbsent, bakery, frame, partsBySide,
                THICK_MAX - CORNER_CAP_DEPTH, y1, z1, THICK_MAX, y2, z2,
                EnumFacing.WEST, EnumFacing.EAST);
        // Full-depth reveal faces (1 px border width x 8 px thickness) continue the adjoining
        // rail and post inner faces around the concave corner.
        addFrameSides(requiredPresent, diagonalAbsent, bakery, frame, partsBySide,
                THICK_MIN, y1, z1, THICK_MAX, y2, z2, firstReveal, secondReveal);
    }

    /**
     * Z-thickness panel corner: two thin Z face caps (outer and inner cap face only) plus two
     * full-depth reveal faces.
     */
    private static void addInnerCornerZ(FaceBakery bakery, TextureAtlasSprite frame,
                                        List<List<Part>> partsBySide, int requiredPresent,
                                        int diagonalAbsent, float x1, float y1, float x2,
                                        float y2, EnumFacing firstReveal,
                                        EnumFacing secondReveal) {
        addFrameSides(requiredPresent, diagonalAbsent, bakery, frame, partsBySide,
                x1, y1, THICK_MIN, x2, y2, THICK_MIN + CORNER_CAP_DEPTH,
                EnumFacing.NORTH, EnumFacing.SOUTH);
        addFrameSides(requiredPresent, diagonalAbsent, bakery, frame, partsBySide,
                x1, y1, THICK_MAX - CORNER_CAP_DEPTH, x2, y2, THICK_MAX,
                EnumFacing.NORTH, EnumFacing.SOUTH);
        addFrameSides(requiredPresent, diagonalAbsent, bakery, frame, partsBySide,
                x1, y1, THICK_MIN, x2, y2, THICK_MAX, firstReveal, secondReveal);
    }

    private static void addFrameSides(int requiredPresent, int requiredAbsent,
                                      FaceBakery bakery, TextureAtlasSprite frame,
                                      List<List<Part>> partsBySide, float x1, float y1,
                                      float z1, float x2, float y2, float z2,
                                      EnumFacing... faces) {
        addFrameSides(all(requiredPresent, requiredAbsent), bakery, frame, partsBySide,
                x1, y1, z1, x2, y2, z2, faces);
    }

    /**
     * Adds a frame box emitting only the listed face directions. Frame boxes omit only the
     * faces hidden at block boundaries between connected pieces; faces looking into the glass
     * opening are kept so the frame depth and back stay visible through the translucent panel.
     */
    private static void addFrameSides(Condition condition, FaceBakery bakery,
                                      TextureAtlasSprite frame, List<List<Part>> partsBySide,
                                      float x1, float y1, float z1, float x2, float y2,
                                      float z2, EnumFacing... faces) {
        BakedQuad[] quads = new BakedQuad[6];
        for (EnumFacing side : faces) {
            quads[side.getIndex()] = makeQuad(bakery, frame, x1, y1, z1, x2, y2, z2, side);
        }
        addPart(new Part(condition, quads), partsBySide);
    }

    private static void addPart(Part part, List<List<Part>> partsBySide) {
        for (EnumFacing side : EnumFacing.values()) {
            if (part.quadsBySide[side.getIndex()] != null) {
                partsBySide.get(side.getIndex()).add(part);
            }
        }
    }

    /**
     * Builds a quad whose UV rectangle is the face's cropped 0..16 window from its model-space
     * bounds, using the same axis orientation FaceBakery assigns to a full block face. Cropped
     * panels, arms and corner reveals therefore keep the wire grid aligned across joints.
     */
    private static BakedQuad makeQuad(FaceBakery bakery, TextureAtlasSprite sprite,
                                      float x1, float y1, float z1, float x2, float y2,
                                      float z2, EnumFacing side) {
        float[] uv;
        switch (side) {
            case DOWN:
                uv = new float[] { x1, FULL - z2, x2, FULL - z1 };
                break;
            case UP:
                uv = new float[] { x1, z1, x2, z2 };
                break;
            case NORTH:
                uv = new float[] { FULL - x2, FULL - y2, FULL - x1, FULL - y1 };
                break;
            case SOUTH:
                uv = new float[] { x1, FULL - y2, x2, FULL - y1 };
                break;
            case WEST:
                uv = new float[] { z1, FULL - y2, z2, FULL - y1 };
                break;
            case EAST:
                uv = new float[] { FULL - z2, FULL - y2, FULL - z1, FULL - y1 };
                break;
            default:
                uv = new float[] { 0.0F, 0.0F, FULL, FULL };
                break;
        }
        BlockFaceUV faceUv = new BlockFaceUV(uv, 0);
        BlockPartFace face = new BlockPartFace(null, -1, "", faceUv);
        return bakery.makeBakedQuad(new Vector3f(x1, y1, z1), new Vector3f(x2, y2, z2), face,
                sprite, side, ModelRotation.X0_Y0, null, true, false);
    }

    @Override
    public List<BakedQuad> getQuads(IBlockState state, EnumFacing side, long rand) {
        if (side == null) {
            return Collections.emptyList();
        }
        EnumFacing.Axis thicknessAxis = EnumFacing.Axis.Z;
        int mask = 0;
        if (state != null) {
            EnumFacing facing = state.getValue(BlockReinforcedGlassSlab.FACING);
            thicknessAxis = facing.getAxis();
            if (state instanceof IExtendedBlockState) {
                Integer value = ((IExtendedBlockState) state)
                        .getValue(BlockReinforcedGlassSlab.CONNECTIONS);
                if (value != null) {
                    mask = value;
                }
            }
        }
        List<List<Part>> panelParts = thicknessAxis == EnumFacing.Axis.X
                ? xThicknessParts : zThicknessParts;
        List<Part> parts = panelParts.get(side.getIndex());
        List<BakedQuad> quads = null;
        for (int i = 0; i < parts.size(); i++) {
            Part part = parts.get(i);
            if (!part.condition.test(mask)) {
                continue;
            }
            if (quads == null) {
                quads = new ArrayList<BakedQuad>(4);
            }
            quads.add(part.quadsBySide[side.getIndex()]);
        }
        return quads == null ? Collections.emptyList() : quads;
    }

    @Override
    public boolean isAmbientOcclusion() {
        return false;
    }

    @Override
    public boolean isGui3d() {
        return true;
    }

    @Override
    public boolean isBuiltInRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleTexture() {
        return particle;
    }

    @Override
    public ItemCameraTransforms getItemCameraTransforms() {
        return ItemCameraTransforms.DEFAULT;
    }

    @Override
    public ItemOverrideList getOverrides() {
        return ItemOverrideList.NONE;
    }

    private interface Condition {
        boolean test(int mask);
    }

    private static Condition all(int requiredPresent, int requiredAbsent) {
        return mask -> (mask & requiredPresent) == requiredPresent
                && (mask & requiredAbsent) == 0;
    }

    private static Condition not(Condition condition) {
        return mask -> !condition.test(mask);
    }

    private static Condition and(Condition first, Condition second) {
        return mask -> first.test(mask) && second.test(mask);
    }

    private static Condition or(Condition first, Condition second) {
        return mask -> first.test(mask) || second.test(mask);
    }

    private static final class Part {
        private final Condition condition;
        private final BakedQuad[] quadsBySide;

        private Part(Condition condition, BakedQuad[] quadsBySide) {
            this.condition = condition;
            this.quadsBySide = quadsBySide;
        }
    }
}
