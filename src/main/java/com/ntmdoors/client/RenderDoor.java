// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.block.BlockDoorGeneric;
import com.ntmdoors.block.BlockVentDoor;
import com.ntmdoors.door.DoorDecl;
import com.ntmdoors.door.DoorDecls;
import com.ntmdoors.door.PartAnim;
import com.ntmdoors.tile.TileEntityDoorGeneric;
import com.ntmdoors.util.Facings;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockModelShapes;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.EnumFaceDirection;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.minecraftforge.client.model.pipeline.LightUtil;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.DoubleBuffer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

/** Draws the OBJ model of a door at its core cell and animates the groups listed in the door's DoorDecl. */
@SideOnly(Side.CLIENT)
public class RenderDoor extends DeviceRenderer<TileEntityDoorGeneric> {

    private static final DoubleBuffer CLIP_BUFFER = BufferUtils.createDoubleBuffer(4);
    private static final ClipPlane[] NO_PLANES = new ClipPlane[0];
    private static final Map<DoorDecl, ClipPlane[]> CLIP_PLANES = new IdentityHashMap<>();

    private static final String HIDDEN_FRAME_FRONT_TOP = "FrameFrontTop";
    private static final String HIDDEN_FRAME_FRONT_BOTTOM = "FrameFrontBottom";
    private static final String HIDDEN_DOOR_FRONT_TOP = "DoorFrontTop";
    private static final String HIDDEN_DOOR_FRONT_BOTTOM = "DoorFrontBottom";
    private static final HiddenRect[] FULL_HALF_RECTS = {
            new HiddenRect(0F, 0F, 1F, 1F)
    };
    private static final HiddenRect[] FRAME_FRONT_TOP_RECTS = {
            new HiddenRect(0F, 0F, 1F, 0.0625F),
            new HiddenRect(0F, 0.0625F, 0.0625F, 1F),
            new HiddenRect(0.9375F, 0.0625F, 1F, 1F)
    };
    private static final HiddenRect[] FRAME_FRONT_BOTTOM_RECTS = {
            new HiddenRect(0F, 0.9375F, 1F, 1F),
            new HiddenRect(0F, 0F, 0.0625F, 0.9375F),
            new HiddenRect(0.9375F, 0F, 1F, 0.9375F)
    };
    private static final HiddenRect[] DOOR_FRONT_TOP_RECTS = {
            new HiddenRect(0.0625F, 0.0625F, 0.9375F, 1F)
    };
    private static final HiddenRect[] DOOR_FRONT_BOTTOM_RECTS = {
            new HiddenRect(0.0625F, 0F, 0.9375F, 0.9375F)
    };

    /**
     * Doors are multiblocks, and large ones (the transition seal is 27x24) extend far beyond the
     * chunk that owns their core. Vanilla only visits the tile entities of chunks inside the camera
     * frustum, so when the player stands next to the door and looks away from the core chunk the
     * whole model vanishes even though most of it is still on screen. Registering the core as a
     * global renderer makes Forge test the door's own (generous) render box instead of the chunk
     * it happens to be anchored in.
     */
    @Override
    public boolean isGlobalRenderer(TileEntityDoorGeneric te) {
        return true;
    }

    @Override
    protected void renderDevice(TileEntityDoorGeneric te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        DoorDecl d = te.getDecl();
        if (d == null) return;
        ObjModel model = doorModel(d);
        if (model == null) return;

        IBlockState state = te.getWorld().getBlockState(te.getPos());
        if (!(state.getBlock() instanceof BlockDoorGeneric)) return;
        EnumFacing facing = state.getValue(BlockDoorGeneric.FACING);
        BlockVentDoor.Mount mount = state.getBlock() instanceof BlockVentDoor
                ? state.getValue(BlockVentDoor.MOUNT) : BlockVentDoor.Mount.WALL;

        float open = te.getOpenFraction(partialTicks);
        boolean mirrored = te.isMirroredLeaf();
        boolean oldDepthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);

        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        // Door textures use binary cutout alpha for glass and windows. Without alpha test the
        // transparent texels still write depth, so the closed QE glass hides the room behind it.
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
        // HBM doors are single-sided in a few places; culling them makes them look invisible
        // from one side, which is exactly the symptom we want to avoid.
        GlStateManager.disableCull();

        if (d == DoorDecls.HIDDEN_DOOR) {
            // The Hidden Door draws its own matrices: the world-lit front halves need camera-space
            // block coordinates, while the remaining OBJ groups keep the standard door transform.
            drawHiddenDoor(d, model, te, x, y, z, facing, open, te.getSkinIndex(), te.isBreached());
        } else {
            pushDoorMatrix(d, x, y, z, facing, mount);
            if (d == DoorDecls.SHROUD_GATEWAY) {
                // The energy and field are segmented groups baked into the model at the same
                // coordinates as the ring and frame. Draw the opaque shell, the active segments,
                // then the glass over the ring.
                drawParts(d, model, open, RenderShroudGateway.OPAQUE_GROUPS, true,
                        te.getSkinIndex(), te.isBreached(), mirrored);
                RenderShroudGateway.drawEnergy(te, model, partialTicks);
                RenderShroudGateway.drawField(te, model, partialTicks);
                drawParts(d, model, open, RenderShroudGateway.GLASS_GROUPS, true,
                        te.getSkinIndex(), te.isBreached(), mirrored);
            } else {
                drawParts(d, model, open, null, true, te.getSkinIndex(), te.isBreached(), mirrored,
                        te.isSwingReversed());
            }
            GlStateManager.popMatrix();
        }

        GlStateManager.enableCull();
        GlStateManager.disableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.disableRescaleNormal();
        GlStateManager.depthMask(oldDepthMask);
    }

    /** OBJ model for a declaration; Roller Curtin sizes are generated from their footprint. */
    static ObjModel doorModel(DoorDecl d) {
        if (d.runtimeModel) {
            return ObjModel.getRollerCurtin(d.maxX - d.minX + 1, d.maxY - d.minY + 1);
        }
        return d.model == null ? null : ObjModel.get(d.model);
    }

    /** Pushes the model-space transform shared by the OBJ door groups. */
    private static void pushDoorMatrix(DoorDecl d, double x, double y, double z, EnumFacing facing) {
        pushDoorMatrix(d, x, y, z, facing, BlockVentDoor.Mount.WALL);
    }

    /** Wall, floor and ceiling mounts for the Vent tip the wall-authored model around the cell centre. */
    private static void pushDoorMatrix(DoorDecl d, double x, double y, double z, EnumFacing facing,
                                       BlockVentDoor.Mount mount) {
        GlStateManager.pushMatrix();
        if (mount == BlockVentDoor.Mount.FLOOR || mount == BlockVentDoor.Mount.CEILING) {
            GlStateManager.translate(x + 0.5, y + 0.5, z + 0.5);
            GlStateManager.rotate(Facings.yaw(facing) + d.modelYaw, 0F, 1F, 0F);
            GlStateManager.rotate(mount == BlockVentDoor.Mount.FLOOR ? 90F : -90F, 1F, 0F, 0F);
            GlStateManager.translate(0, -0.5, 0);
        } else {
            GlStateManager.translate(x + 0.5, y, z + 0.5);      // bottom centre of the core cell
            GlStateManager.rotate(Facings.yaw(facing) + d.modelYaw, 0F, 1F, 0F);
        }
        GlStateManager.translate(d.modelX, d.modelY, d.modelZ);
    }

    /**
     * Draws the requested groups. When {@code clip} is true, animated groups are clipped to the
     * model-local bounds in the DoorDecl. HBM uses this to hide sliding panels inside their frame.
     */
    static void drawParts(DoorDecl d, ObjModel model, float open, Collection<String> only, boolean clip,
                          int skin, boolean hideAnimated) {
        drawParts(d, model, open, only, clip, skin, hideAnimated, false);
    }

    /**
     * Draws the requested groups. A {@code mirrored} leaf is reflected across the model YZ plane
     * before its animation, so its hinge and swing sit on the opposite side; callers disable face
     * culling, which keeps the reflected winding visible.
     */
    static void drawParts(DoorDecl d, ObjModel model, float open, Collection<String> only, boolean clip,
                          int skin, boolean hideAnimated, boolean mirrored) {
        drawParts(d, model, open, only, clip, skin, hideAnimated, mirrored, false);
    }

    /**
     * Draws the requested groups. {@code reversed} negates the rotation of animated groups so a
     * swing-away door opens toward the opposite side of its plane; it is only honoured for decls
     * with {@code swingAwayFromOpener}.
     */
    static void drawParts(DoorDecl d, ObjModel model, float open, Collection<String> only, boolean clip,
                          int skin, boolean hideAnimated, boolean mirrored, boolean reversed) {
        ClipPlane[] planes = clip ? clipPlanes(d) : NO_PLANES;
        // These planes are fixed in model space. They must be specified before the animated
        // group matrix is pushed, otherwise they would follow the sliding panel instead of the frame.
        for (ClipPlane plane : planes) plane.apply();

        Map<String, KeyframeAnimation> keyframes = d.keyframeAnim == null
                ? Collections.emptyMap() : KeyframeAnimation.get(d.keyframeAnim);
        ResourceLocation boundTexture = null;

        for (String group : model.groups()) {
            if (only != null) {
                if (!only.contains(group)) continue;
            } else if (!d.renderGroups.isEmpty() && !d.renderGroups.contains(group)) {
                continue;
            }

            List<PartAnim> steps = d.anims.get(group);
            KeyframeAnimation keyframe = keyframes.get(group);
            if (hideAnimated && (steps != null || keyframe != null)) continue;
            // State-dependent part textures (for example the security door's keypad LED) replace
            // the closed texture once the opening animation has started.
            ResourceLocation openTexture = open > 0.02F ? d.openPartTextures.get(group) : null;
            ResourceLocation texture = openTexture != null ? openTexture : d.textureForPart(skin, group);
            if (!texture.equals(boundTexture)) {
                Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
                boundTexture = texture;
            }

            // Static groups normally ignore the clip bounds, because most doors only need to hide
            // their moving panel. Cropped variants such as the single-column QE door also need to
            // clip their frame so it does not extend across the neighbouring cell.
            boolean clipGroup = steps != null || keyframe != null || d.clipAllGroups;
            if (clipGroup) {
                for (ClipPlane plane : planes) GL11.glEnable(plane.id);
            }

            GlStateManager.pushMatrix();
            // Reflected leaves apply S first so the ordinary animation steps act on mirrored geometry.
            if (mirrored) GlStateManager.scale(-1F, 1F, 1F);
            if (keyframe != null) {
                keyframe.apply(open);
            } else {
                applySteps(steps, open, reversed && d.swingAwayFromOpener);
            }
            model.draw(group);
            GlStateManager.popMatrix();

            if (clipGroup) {
                for (ClipPlane plane : planes) GL11.glDisable(plane.id);
            }
        }
    }

    /** Model-local clipping planes configured by the door, cached because decls are immutable after setup. */
    private static ClipPlane[] clipPlanes(DoorDecl d) {
        ClipPlane[] cached = CLIP_PLANES.get(d);
        if (cached != null) return cached;
        List<ClipPlane> planes = new ArrayList<>(6);
        if (!Double.isInfinite(d.clipMinX)) planes.add(new ClipPlane(GL11.GL_CLIP_PLANE0, 1, 0, 0, -d.clipMinX));
        if (!Double.isInfinite(d.clipMaxX)) planes.add(new ClipPlane(GL11.GL_CLIP_PLANE1, -1, 0, 0, d.clipMaxX));
        if (!Double.isInfinite(d.clipMinY)) planes.add(new ClipPlane(GL11.GL_CLIP_PLANE2, 0, 1, 0, -d.clipMinY));
        if (!Double.isInfinite(d.clipMaxY)) planes.add(new ClipPlane(GL11.GL_CLIP_PLANE3, 0, -1, 0, d.clipMaxY));
        if (!Double.isInfinite(d.clipMinZ)) planes.add(new ClipPlane(GL11.GL_CLIP_PLANE4, 0, 0, 1, -d.clipMinZ));
        if (!Double.isInfinite(d.clipMaxZ)) planes.add(new ClipPlane(GL11.GL_CLIP_PLANE5, 0, 0, -1, d.clipMaxZ));
        ClipPlane[] result = planes.toArray(NO_PLANES);
        CLIP_PLANES.put(d, result);
        return result;
    }

    private static final class ClipPlane {
        final int id;
        final double a, b, c, d;

        ClipPlane(int id, double a, double b, double c, double d) {
            this.id = id;
            this.a = a;
            this.b = b;
            this.c = c;
            this.d = d;
        }

        void apply() {
            clipPlane(id, a, b, c, d);
        }
    }

    private static void applySteps(@Nullable List<PartAnim> steps, float open, boolean reversed) {
        if (steps == null) return;
        for (PartAnim a : steps) {
            float p = a.progress(open);
            if (a.type == PartAnim.Type.TRANSLATE) {
                GlStateManager.translate(a.x * p, a.y * p, a.z * p);
            } else {
                GlStateManager.translate(a.px, a.py, a.pz);
                double angle = reversed ? -a.angle : a.angle;
                GlStateManager.rotate((float) (angle * p), (float) a.x, (float) a.y, (float) a.z);
                GlStateManager.translate(-a.px, -a.py, -a.pz);
            }
        }
    }

    /**
     * Draws the Hidden Door. Its front face is split into top and bottom half-tile groups; when a
     * half has an assigned block texture, the static frame strips and moving leaf front of that
     * half use the block's atlas sprite instead of the model's default dark texture. The front
     * faces are drawn with vanilla block-style world lighting so they match normal blocks.
     */
    private static void drawHiddenDoor(DoorDecl d, ObjModel model, TileEntityDoorGeneric te,
                                       double x, double y, double z, EnumFacing facing, float open,
                                       int skin, boolean hideAnimated) {
        World world = te.getWorld();
        BlockPos corePos = te.getPos();
        BlockPos topPos = corePos.up();
        Minecraft mc = Minecraft.getMinecraft();
        HiddenPanel top = hiddenPanel(te, true, facing, d, skin, mc, world, topPos);
        HiddenPanel bottom = hiddenPanel(te, false, facing, d, skin, mc, world, corePos);

        // Back, frame edges and hinges keep the normal OBJ path in door-local model space.
        pushDoorMatrix(d, x, y, z, facing);
        for (String group : model.groups()) {
            if (isHiddenFrontGroup(group)) continue;
            List<PartAnim> steps = d.anims.get(group);
            if (hideAnimated && steps != null) continue;
            mc.getTextureManager().bindTexture(d.textureForPart(skin, group));
            GlStateManager.pushMatrix();
            applySteps(steps, open, false);
            model.draw(group);
            GlStateManager.popMatrix();
        }
        GlStateManager.popMatrix();

        // The panel relies on the world lightmap texture unit for normal block lighting; the TESR
        // pass already enables it, but re-enabling keeps it active if an earlier renderer disabled it.
        mc.entityRenderer.enableLightmap();

        // Closed and intact: each half is one full 1x1 face quad.
        if (!hideAnimated && open <= 0F) {
            drawHiddenPanelPiece(world, topPos, top, facing, FULL_HALF_RECTS,
                    x, y + 1.0D, z, 0F, 0.0D, 0.0D);
            drawHiddenPanelPiece(world, corePos, bottom, facing, FULL_HALF_RECTS,
                    x, y, z, 0F, 0.0D, 0.0D);
            return;
        }

        // Opening or breached: static frame strips stay on the front plane; the leaf front pieces
        // swing around the hinge. An unassigned half uses the default dark panel texture.
        drawHiddenPanelPiece(world, topPos, top, facing, FRAME_FRONT_TOP_RECTS,
                x, y + 1.0D, z, 0F, 0.0D, 0.0D);
        drawHiddenPanelPiece(world, corePos, bottom, facing, FRAME_FRONT_BOTTOM_RECTS,
                x, y, z, 0F, 0.0D, 0.0D);
        if (!hideAnimated) {
            drawHiddenAnimatedFront(d, HIDDEN_DOOR_FRONT_TOP, top, world, topPos, facing, open,
                    x, y + 1.0D, z);
            drawHiddenAnimatedFront(d, HIDDEN_DOOR_FRONT_BOTTOM, bottom, world, corePos, facing, open,
                    x, y, z);
        }
    }

    private static boolean isHiddenFrontGroup(String group) {
        return HIDDEN_FRAME_FRONT_TOP.equals(group) || HIDDEN_FRAME_FRONT_BOTTOM.equals(group)
                || HIDDEN_DOOR_FRONT_TOP.equals(group) || HIDDEN_DOOR_FRONT_BOTTOM.equals(group);
    }

    /**
     * Resolves the tint, shading flags, texture and corner AO of one front half. The block is
     * stored as registry name + item metadata; an unassigned half uses the default dark texture
     * with neutral tint and the same world lighting/AO as a normal block face.
     */
    private static HiddenPanel hiddenPanel(TileEntityDoorGeneric te, boolean top, EnumFacing facing,
                                           DoorDecl d, int skin, Minecraft mc, World world,
                                           BlockPos halfPos) {
        BlockModelShapes shapes = mc.getBlockRendererDispatcher().getBlockModelShapes();
        String blockName = te.getHiddenFrontBlock(top);
        Block block = blockName == null || blockName.isEmpty() ? null : Block.getBlockFromName(blockName);
        if (block != null) {
            IBlockState state = block.getStateFromMeta(te.getHiddenFrontMeta(top));
            IBakedModel blockModel = shapes.getModelForState(state);
            BakedQuad frontQuad = hiddenFacingQuad(blockModel, state, facing);
            // Use the block model's front-face tint and shading flags so leaves pick up their biome
            // color while ordinary side faces stay untinted, as they do on a normal block.
            int tintIndex = frontQuad != null && frontQuad.hasTintIndex() ? frontQuad.getTintIndex() : -1;
            boolean applyDiffuse = frontQuad == null || frontQuad.shouldApplyDiffuseLighting();
            boolean ao = blockModel.isAmbientOcclusion(state);
            TextureAtlasSprite sprite = shapes.getTexture(state);
            int tintColor = hiddenTintColor(mc, state, world, halfPos, tintIndex);
            return new HiddenPanel(tintColor, applyDiffuse, TextureMap.LOCATION_BLOCKS_TEXTURE,
                    sprite.getMinU(), sprite.getMinV(), sprite.getMaxU(), sprite.getMaxV(),
                    hiddenCornerAo(world, halfPos, facing, ao));
        }
        return new HiddenPanel(0xFFFFFF, true, d.textureForPart(skin, HIDDEN_FRAME_FRONT_TOP),
                0F, 0F, 1F, 1F, hiddenCornerAo(world, halfPos, facing, true));
    }

    private static int hiddenTintColor(Minecraft mc, IBlockState state, World world, BlockPos halfPos,
                                       int tintIndex) {
        if (tintIndex < 0) return 0xFFFFFF;
        int color = mc.getBlockColors().colorMultiplier(state, world, halfPos, tintIndex);
        return color < 0 ? 0xFFFFFF : color & 0xFFFFFF;
    }

    /**
     * Smooth-lighting occlusion values for the four corners of a panel half (left-top, left-bottom,
     * right-top, right-bottom). Each corner samples the three cells around it in the air layer
     * directly in front of the face, matching how vanilla block-face AO is sampled.
     */
    private static float[] hiddenCornerAo(World world, BlockPos halfPos, EnumFacing facing, boolean enabled) {
        float[] ao = {1F, 1F, 1F, 1F};
        if (!enabled) return ao;
        Vec3i normal = facing.getDirectionVec();
        int leftX = -normal.getZ();
        int leftZ = normal.getX();
        BlockPos outer = halfPos.offset(facing);
        for (int uSide = 0; uSide < 2; uSide++) {
            int hx = uSide == 0 ? leftX : -leftX;
            int hz = uSide == 0 ? leftZ : -leftZ;
            for (int vSide = 0; vSide < 2; vSide++) {
                int vy = vSide == 0 ? 1 : -1;
                float sideH = world.getBlockState(outer.add(hx, 0, hz)).getAmbientOcclusionLightValue();
                float sideV = world.getBlockState(outer.add(0, vy, 0)).getAmbientOcclusionLightValue();
                float corner = world.getBlockState(outer.add(hx, vy, hz)).getAmbientOcclusionLightValue();
                ao[uSide * 2 + vSide] = (sideH + sideV + corner) / 3F;
            }
        }
        return ao;
    }

    @Nullable
    private static BakedQuad hiddenFacingQuad(IBakedModel model, IBlockState state, EnumFacing facing) {
        BakedQuad quad = findHiddenFacingQuad(model.getQuads(state, facing, 0L), facing);
        return quad != null ? quad : findHiddenFacingQuad(model.getQuads(state, null, 0L), facing);
    }

    @Nullable
    private static BakedQuad findHiddenFacingQuad(@Nullable List<BakedQuad> quads, EnumFacing facing) {
        if (quads == null) return null;
        for (BakedQuad quad : quads) {
            if (quad.getFace() == facing) return quad;
        }
        return null;
    }

    /** Draws the moving front face of DoorFrontTop or DoorFrontBottom around the hinge axis. */
    private static void drawHiddenAnimatedFront(DoorDecl d, String group, HiddenPanel panel, World world,
                                                BlockPos halfPos, EnumFacing facing, float open,
                                                double x, double y, double z) {
        float angle = 0F;
        double pivotX = 0.0D;
        double pivotZ = 0.0D;
        List<PartAnim> steps = d.anims.get(group);
        if (steps != null) {
            for (PartAnim a : steps) {
                if (a.type != PartAnim.Type.ROTATE) continue;
                // Hidden Door front pieces only have the Y-axis hinge rotation; a Y rotation keeps
                // the same axis after the model's Y-only facing yaw.
                angle = (float) (a.angle * a.progress(open));
                pivotX = 0.5D + Facings.worldX(a.px, a.pz, facing);
                pivotZ = 0.5D + Facings.worldZ(a.px, a.pz, facing);
                break;
            }
        }
        HiddenRect[] rects = HIDDEN_DOOR_FRONT_TOP.equals(group)
                ? DOOR_FRONT_TOP_RECTS : DOOR_FRONT_BOTTOM_RECTS;
        drawHiddenPanelPiece(world, halfPos, panel, facing, rects, x, y, z, angle, pivotX, pivotZ);
    }

    /**
     * Emits the front-face pieces with standard lighting disabled, the current world lightmap
     * coordinate sampled from the air cell in front of this half, and vertex colors carrying face
     * shading, tint and corner AO. The matrix places the quad in camera-space world-aligned cell
     * coordinates; {@code pivotedAngle} rotates moving leaf pieces around the vertical hinge, and
     * static pieces pass 0.
     */
    private static void drawHiddenPanelPiece(World world, BlockPos halfPos, HiddenPanel panel,
                                             EnumFacing facing, HiddenRect[] rects, double x, double y,
                                             double z, float pivotedAngle, double pivotX, double pivotZ) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.getTextureManager().bindTexture(panel.texture);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        if (lighting) GlStateManager.disableLighting();

        // The lightmap texture unit multiplies the panel texture just like a normal block; sample
        // the air cell directly in front of this half so its sky/block light matches the wall.
        int combined = world.getCombinedLight(halfPos.offset(facing), 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit,
                (float) (combined & 0xFFFF), (float) ((combined >>> 16) & 0xFFFF));

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        if (pivotedAngle != 0F) {
            GlStateManager.translate(pivotX, 0.0D, pivotZ);
            GlStateManager.rotate(pivotedAngle, 0F, 1F, 0F);
            GlStateManager.translate(-pivotX, 0.0D, -pivotZ);
        }

        float diffuse = panel.applyDiffuseLighting ? LightUtil.diffuseLight(facing) : 1F;
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (HiddenRect rect : rects) {
            emitHiddenPanelRect(buffer, facing, panel, rect, diffuse);
        }
        tessellator.draw();

        GlStateManager.popMatrix();
        GlStateManager.color(1F, 1F, 1F, 1F);
        if (lighting) GlStateManager.enableLighting();
    }

    /**
     * Emits one front-face quad. U runs from the viewer's left to right and V runs from the top of
     * the half down, matching the area-UV layout and keeping lighting continuous across pieces.
     */
    private static void emitHiddenPanelRect(BufferBuilder buffer, EnumFacing facing, HiddenPanel panel,
                                            HiddenRect rect, float diffuse) {
        EnumFaceDirection faceDirection = EnumFaceDirection.getFacing(facing);
        Vec3i normal = facing.getDirectionVec();
        int leftX = -normal.getZ();
        int leftZ = normal.getX();
        for (int i = 0; i < 4; i++) {
            EnumFaceDirection.VertexInformation info = faceDirection.getVertexInformation(i);
            float cx = info.xIndex == EnumFacing.WEST.getIndex() ? 0F : 1F;
            float cy = info.yIndex == EnumFacing.DOWN.getIndex() ? 0F : 1F;
            float cz = info.zIndex == EnumFacing.NORTH.getIndex() ? 0F : 1F;
            float across = (cx - 0.5F) * leftX + (cz - 0.5F) * leftZ;
            float uStd = 0.5F - across;
            float vStd = 1F - cy;
            float u = rect.uMin + uStd * (rect.uMax - rect.uMin);
            float v = rect.vMin + vStd * (rect.vMax - rect.vMin);
            double px = 0.5D + normal.getX() * 0.5D + leftX * (0.5D - u);
            double py = 1.0D - v;
            double pz = 0.5D + normal.getZ() * 0.5D + leftZ * (0.5D - u);
            float texU = panel.minU + u * (panel.maxU - panel.minU);
            float texV = panel.minV + v * (panel.maxV - panel.minV);
            float shade = diffuse * hiddenCornerAoAt(panel.cornerAo, u, v);
            int r = hiddenColorChannel((panel.tintColor >> 16) & 255, shade);
            int g = hiddenColorChannel((panel.tintColor >> 8) & 255, shade);
            int b = hiddenColorChannel(panel.tintColor & 255, shade);
            buffer.pos(px, py, pz).tex(texU, texV).color(r, g, b, 255).endVertex();
        }
    }

    private static float hiddenCornerAoAt(float[] ao, float u, float v) {
        float left = ao[0] + (ao[1] - ao[0]) * v;
        float right = ao[2] + (ao[3] - ao[2]) * v;
        return left + (right - left) * u;
    }

    private static int hiddenColorChannel(int tintChannel, float shade) {
        int value = (int) (tintChannel * shade);
        return value < 0 ? 0 : Math.min(value, 255);
    }

    private static final class HiddenRect {
        final float uMin, vMin, uMax, vMax;

        HiddenRect(float uMin, float vMin, float uMax, float vMax) {
            this.uMin = uMin;
            this.vMin = vMin;
            this.uMax = uMax;
            this.vMax = vMax;
        }
    }

    private static final class HiddenPanel {
        final int tintColor;
        final boolean applyDiffuseLighting;
        final ResourceLocation texture;
        final float minU, minV, maxU, maxV;
        /** Corner AO values: left-top, left-bottom, right-top, right-bottom. */
        final float[] cornerAo;

        HiddenPanel(int tintColor, boolean applyDiffuseLighting, ResourceLocation texture,
                    float minU, float minV, float maxU, float maxV, float[] cornerAo) {
            this.tintColor = tintColor;
            this.applyDiffuseLighting = applyDiffuseLighting;
            this.texture = texture;
            this.minU = minU;
            this.minV = minV;
            this.maxU = maxU;
            this.maxV = maxV;
            this.cornerAo = cornerAo;
        }
    }

    private static void clipPlane(int plane, double a, double b, double c, double d) {
        CLIP_BUFFER.clear();
        CLIP_BUFFER.put(a).put(b).put(c).put(d);
        CLIP_BUFFER.flip();
        GL11.glClipPlane(plane, CLIP_BUFFER);
    }
}
