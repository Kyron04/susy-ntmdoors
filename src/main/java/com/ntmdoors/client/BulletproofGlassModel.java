// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.NTMDoors;
import com.ntmdoors.block.BlockBulletproofGlass;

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
 * Dynamic baked model for Bulletproof Glass. Instead of a fixed multipart blockstate, the block
 * supplies a face/diagonal connection mask through {@link BlockBulletproofGlass#CONNECTIONS} and
 * this model returns the matching glass faces and frame beams:
 *
 * <ul>
 *   <li>a glass face is shown when that side has no glass neighbour, cropped 1 px inside each
 *       edge whose outer beam is present so translucent glass never covers a beam face in the
 *       same plane and the border stays visible regardless of quad draw order;</li>
 *   <li>an outer beam is shown on an edge when both adjacent sides are open air (convex crease);</li>
 *   <li>an inner vertical corner post is shown on a vertical edge when both adjacent horizontal
 *       sides are glass but the diagonal air cell is open (concave room/L-corner). It sits in
 *       that open diagonal cell so it is visible at the corner and meets neighbouring outer
 *       rails flush. Horizontal concave creases intentionally get no inner beam so stepped or
 *       offset corners do not sprout short horizontal stubs;</li>
 *   <li>solid glass interiors (glass or other diagonal occupants) stay beam-free.</li>
 * </ul>
 *
 * <p>Outer beams use the inside-block edge geometry. At a concave vertical corner only the block
 * diagonally opposite the open cell qualifies, so a corner gets one post rather than overlapping
 * per-block pieces.</p>
 */
@SideOnly(Side.CLIENT)
public final class BulletproofGlassModel implements IBakedModel {

    private static final ModelResourceLocation MODEL_LOCATION =
            new ModelResourceLocation(NTMDoors.MODID + ":bulletproof_glass", "normal");
    private static final ResourceLocation GLASS_TEXTURE =
            new ResourceLocation(NTMDoors.MODID, "blocks/bulletproof_glass");
    private static final ResourceLocation FRAME_TEXTURE =
            new ResourceLocation(NTMDoors.MODID, "blocks/bulletproof_glass_frame");
    private static final float FULL = 16.0F;
    private static final float PIXEL = 1.0F;
    private static final float GLASS_INSET = 0.01F;
    private static final float GLASS_THICKNESS = 0.01F;

    private final List<List<Part>> partsBySide;
    private final TextureAtlasSprite particle;

    private BulletproofGlassModel(TextureAtlasSprite frameSprite, TextureAtlasSprite glassSprite) {
        this.particle = glassSprite;
        this.partsBySide = new ArrayList<List<Part>>(6);
        for (int side = 0; side < 6; side++) {
            partsBySide.add(new ArrayList<Part>());
        }
        FaceBakery bakery = new FaceBakery();
        addGlassFaces(bakery, glassSprite);
        for (int edge = 0; edge < BlockBulletproofGlass.EDGE_SIDES.length; edge++) {
            EnumFacing first = BlockBulletproofGlass.EDGE_SIDES[edge][0];
            EnumFacing second = BlockBulletproofGlass.EDGE_SIDES[edge][1];
            int firstBit = 1 << first.getIndex();
            int secondBit = 1 << second.getIndex();
            BakedQuad[] outerQuads = makeBeamQuads(bakery, frameSprite, beamBox(first, second));
            addPart(new Part(0, firstBit | secondBit, outerQuads));
            // Only vertical edges get concave inner posts; horizontal concave creases would
            // produce short stubs above/below outer rails at stepped/offset corners.
            if (first.getAxis() != EnumFacing.Axis.Y && second.getAxis() != EnumFacing.Axis.Y) {
                BakedQuad[] innerQuads = makeBeamQuads(bakery, frameSprite,
                        innerPostBox(first, second));
                addPart(new Part(firstBit | secondBit,
                        1 << (BlockBulletproofGlass.DIAGONAL_SHIFT + edge), innerQuads));
            }
        }
    }

    /** Replaces the placeholder baked model once textures are stitched. */
    public static void install(ModelBakeEvent event) {
        TextureAtlasSprite glass = ModelLoader.defaultTextureGetter().apply(GLASS_TEXTURE);
        TextureAtlasSprite frame = ModelLoader.defaultTextureGetter().apply(FRAME_TEXTURE);
        event.getModelRegistry().putObject(MODEL_LOCATION,
                new BulletproofGlassModel(frame, glass));
    }

    private void addGlassFaces(FaceBakery bakery, TextureAtlasSprite glass) {
        EnumFacing[] sides = EnumFacing.values();
        for (EnumFacing side : sides) {
            float[] base = glassFaceBox(side);
            EnumFacing[] adjacent = new EnumFacing[4];
            int count = 0;
            for (EnumFacing other : sides) {
                if (other.getAxis() != side.getAxis()) {
                    adjacent[count++] = other;
                }
            }
            // Crop the glass opening 1 px inside each edge whose outer beam is present (the
            // edge's adjacent side is open air) so translucent glass never covers a beam face
            // in the same plane. Where the adjacent side connects to glass the glass reaches
            // the block boundary, keeping the 64x64 wire grid aligned across blocks.
            for (int state = 0; state < 16; state++) {
                float[] box = base.clone();
                int present = 0;
                int absent = 1 << side.getIndex();
                for (int i = 0; i < 4; i++) {
                    EnumFacing other = adjacent[i];
                    int bit = 1 << other.getIndex();
                    if ((state & (1 << i)) != 0) {
                        present |= bit;
                        continue;
                    }
                    absent |= bit;
                    int axis = other.getAxis().ordinal();
                    if (other.getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE) {
                        box[axis] = Math.max(box[axis], PIXEL);
                    } else {
                        box[axis + 3] = Math.min(box[axis + 3], FULL - PIXEL);
                    }
                }
                BakedQuad[] quads = new BakedQuad[6];
                quads[side.getIndex()] = makeModelQuad(bakery, glass, box[0], box[1], box[2],
                        box[3], box[4], box[5], side);
                addPart(new Part(present, absent, quads));
            }
        }
    }

    private static float[] glassFaceBox(EnumFacing side) {
        switch (side) {
            case DOWN:
                return new float[] { 0.0F, GLASS_INSET, 0.0F, FULL, GLASS_INSET + GLASS_THICKNESS,
                        FULL };
            case UP:
                return new float[] { 0.0F, FULL - GLASS_THICKNESS - GLASS_INSET, 0.0F, FULL,
                        FULL - GLASS_INSET, FULL };
            case NORTH:
                return new float[] { 0.0F, 0.0F, GLASS_INSET, FULL, FULL,
                        GLASS_INSET + GLASS_THICKNESS };
            case SOUTH:
                return new float[] { 0.0F, 0.0F, FULL - GLASS_THICKNESS - GLASS_INSET, FULL, FULL,
                        FULL - GLASS_INSET };
            case WEST:
                return new float[] { GLASS_INSET, 0.0F, 0.0F, GLASS_INSET + GLASS_THICKNESS, FULL,
                        FULL };
            case EAST:
                return new float[] { FULL - GLASS_THICKNESS - GLASS_INSET, 0.0F, 0.0F,
                        FULL - GLASS_INSET, FULL, FULL };
            default:
                return new float[] { 0.0F, 0.0F, 0.0F, FULL, FULL, FULL };
        }
    }

    private static BakedQuad[] makeBeamQuads(FaceBakery bakery, TextureAtlasSprite frame,
                                             float[] box) {
        BakedQuad[] quads = new BakedQuad[6];
        for (EnumFacing side : EnumFacing.values()) {
            quads[side.getIndex()] = makeQuad(bakery, frame, box[0], box[1], box[2],
                    box[3], box[4], box[5], side);
        }
        return quads;
    }

    private void addPart(Part part) {
        for (EnumFacing side : EnumFacing.values()) {
            if (part.quadsBySide[side.getIndex()] != null) {
                partsBySide.get(side.getIndex()).add(part);
            }
        }
    }

    private static BakedQuad makeQuad(FaceBakery bakery, TextureAtlasSprite sprite,
                                      float x1, float y1, float z1, float x2, float y2, float z2,
                                      EnumFacing side) {
        BlockFaceUV uv = new BlockFaceUV(new float[] { 0.0F, 0.0F, 16.0F, 16.0F }, 0);
        BlockPartFace face = new BlockPartFace(null, -1, "", uv);
        return bakery.makeBakedQuad(new Vector3f(x1, y1, z1), new Vector3f(x2, y2, z2), face,
                sprite, side, ModelRotation.X0_Y0, null, true, false);
    }

    /**
     * Builds a glass quad whose UV rectangle is the cropped 0..16 window from its model-space
     * bounds, using FaceBakery's per-side axis orientation so the wire grid stays aligned across
     * cropped openings and neighbouring blocks.
     */
    private static BakedQuad makeModelQuad(FaceBakery bakery, TextureAtlasSprite sprite,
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

    /**
     * Builds a 1 px outer edge beam spanning the block along the edge axis, inside the block
     * bounds.
     */
    private static float[] beamBox(EnumFacing first, EnumFacing second) {
        float[] box = { 0.0F, 0.0F, 0.0F, FULL, FULL, FULL };
        placeBand(box, first);
        placeBand(box, second);
        return box;
    }

    private static void placeBand(float[] box, EnumFacing side) {
        int axis = side.getAxis().ordinal();
        if (side.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE) {
            box[axis] = FULL - PIXEL;
            box[axis + 3] = FULL;
        } else {
            box[axis] = 0.0F;
            box[axis + 3] = PIXEL;
        }
    }

    /**
     * Concave vertical corner post: a 1x1 px full-height column in the open diagonal cell just
     * outside both adjacent horizontal faces, so the post is exposed at the room corner.
     */
    private static float[] innerPostBox(EnumFacing first, EnumFacing second) {
        float[] box = { 0.0F, 0.0F, 0.0F, FULL, FULL, FULL };
        placeOutsideBand(box, first);
        placeOutsideBand(box, second);
        return box;
    }

    private static void placeOutsideBand(float[] box, EnumFacing side) {
        int axis = side.getAxis().ordinal();
        if (side.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE) {
            box[axis] = FULL;
            box[axis + 3] = FULL + PIXEL;
        } else {
            box[axis] = -PIXEL;
            box[axis + 3] = 0.0F;
        }
    }

    @Override
    public List<BakedQuad> getQuads(IBlockState state, EnumFacing side, long rand) {
        if (side == null) {
            return Collections.emptyList();
        }
        int mask = 0;
        if (state instanceof IExtendedBlockState) {
            Integer value = ((IExtendedBlockState) state)
                    .getValue(BlockBulletproofGlass.CONNECTIONS);
            if (value != null) {
                mask = value;
            }
        }
        List<Part> parts = partsBySide.get(side.getIndex());
        List<BakedQuad> quads = null;
        for (int i = 0; i < parts.size(); i++) {
            Part part = parts.get(i);
            if (!part.isActive(mask)) {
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

    private static final class Part {
        private final int requiredPresent;
        private final int requiredAbsent;
        private final BakedQuad[] quadsBySide;

        private Part(int requiredPresent, int requiredAbsent, BakedQuad[] quadsBySide) {
            this.requiredPresent = requiredPresent;
            this.requiredAbsent = requiredAbsent;
            this.quadsBySide = quadsBySide;
        }

        private boolean isActive(int mask) {
            return (mask & requiredPresent) == requiredPresent
                    && (mask & requiredAbsent) == 0;
        }
    }
}
