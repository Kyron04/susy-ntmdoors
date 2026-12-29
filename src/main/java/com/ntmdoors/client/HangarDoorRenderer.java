// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.client;

import com.ntmdoors.block.BlockDoorGeneric;
import com.ntmdoors.door.DoorDecl;
import com.ntmdoors.door.PartAnim;
import com.ntmdoors.tile.TileEntityDoorGeneric;
import com.ntmdoors.util.Facings;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Per-cell, per-vertex lighting renderer for the Hangar Door.
 *
 * <p>The stock OBJ path draws a whole door with one TESR lightmap sampled at the core cell. The
 * Hangar Door is 27x14 blocks, so that makes a bright side wash over the dark side and ignores
 * light variation along the plane. This renderer subdivides every axis-aligned face onto the
 * block grid and emits per-vertex world lightmap values: front-facing faces sample the air cell
 * on the front side, back-facing faces sample the air cell on the back side, and thin edge faces
 * use the brighter of the two adjacent side cells. The subdivided patches still use the exact OBJ
 * UVs and textures, so the appearance is unchanged apart from lighting.</p>
 */
final class HangarDoorRenderer {

    private static final int SIDE_FRONT = 0;   // normal -Z (door front)
    private static final int SIDE_BACK = 1;    // normal +Z (door back)
    private static final int SIDE_EDGE = 2;

    private static final String[] LEAF_IDS = {
            "L_Outer", "L_Mid", "L_Center", "R_Center", "R_Mid", "R_Outer"
    };

    private static final double EPS = 1.0E-4D;

    private static final int CACHE_X_MIN = -16;
    private static final int CACHE_X_MAX = 16;
    private static final int CACHE_Y_MIN = -2;
    private static final int CACHE_Y_MAX = 16;
    private static final int CACHE_X_COUNT = CACHE_X_MAX - CACHE_X_MIN + 1;
    private static final int CACHE_Y_COUNT = CACHE_Y_MAX - CACHE_Y_MIN + 1;
    private static final int CACHE_SIZE = CACHE_X_COUNT * CACHE_Y_COUNT;
    private static final int[] FRONT_CACHE = new int[CACHE_SIZE];
    private static final int[] BACK_CACHE = new int[CACHE_SIZE];

    private static final Map<ResourceLocation, Mesh> MESH_CACHE = new HashMap<>();

    private HangarDoorRenderer() {
    }

    static void clear() {
        MESH_CACHE.clear();
    }

    static void render(TileEntityDoorGeneric te, DoorDecl d, ObjModel model, float open, boolean breached) {
        World world = te.getWorld();
        if (world == null) return;
        BlockPos core = te.getPos();
        IBlockState state = world.getBlockState(core);
        if (!(state.getBlock() instanceof BlockDoorGeneric)) return;
        EnumFacing facing = state.getValue(BlockDoorGeneric.FACING);

        Mesh mesh = MESH_CACHE.get(d.model);
        if (mesh == null) {
            mesh = buildMesh(d, model);
            MESH_CACHE.put(d.model, mesh);
        }

        double[] leafDx = new double[LEAF_IDS.length];
        for (int i = 0; i < LEAF_IDS.length; i++) {
            List<PartAnim> steps = d.anims.get("Leaf_" + LEAF_IDS[i] + "_Sheet");
            if (steps == null) continue;
            double dx = 0D;
            for (PartAnim step : steps) {
                if (step.type == PartAnim.Type.TRANSLATE) dx += step.x * step.progress(open);
            }
            leafDx[i] = dx;
        }

        Map<ResourceLocation, List<GroupMesh>> batches = new LinkedHashMap<>();
        for (GroupMesh group : mesh.groups) {
            if (breached && group.animated) continue;
            ResourceLocation texture = d.textureForPart(0, group.name);
            batches.computeIfAbsent(texture, k -> new ArrayList<>()).add(group);
        }
        if (batches.isEmpty()) return;

        Arrays.fill(FRONT_CACHE, -1);
        Arrays.fill(BACK_CACHE, -1);

        Minecraft mc = Minecraft.getMinecraft();
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        if (lighting) GlStateManager.disableLighting();
        // The TESR pass normally enables the lightmap already; calling enableLightmap keeps the
        // second texture unit valid if another renderer left it off.
        mc.entityRenderer.enableLightmap();
        GlStateManager.color(1F, 1F, 1F, 1F);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        for (Map.Entry<ResourceLocation, List<GroupMesh>> batch : batches.entrySet()) {
            mc.getTextureManager().bindTexture(batch.getKey());
            buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_LMAP_COLOR);
            for (GroupMesh group : batch.getValue()) {
                double dx = group.leafIndex >= 0 ? leafDx[group.leafIndex] : 0D;
                for (Patch patch : group.patches) {
                    int cx = (int) Math.floor(patch.centerX + dx + 0.5D + EPS);
                    int cy = (int) Math.floor(patch.centerY + EPS);
                    int combined;
                    if (patch.side == SIDE_FRONT) {
                        combined = frontLight(world, core, facing, cx, cy);
                    } else if (patch.side == SIDE_BACK) {
                        combined = backLight(world, core, facing, cx, cy);
                    } else {
                        combined = edgeLight(world, core, facing, patch, dx, cx, cy);
                    }
                    int lightU = combined & 0xFFFF;
                    int lightV = (combined >>> 16) & 0xFFFF;
                    int color = Math.max(0, Math.min(255, (int) (patch.shade * 255F + 0.5F)));
                    for (int v = 0; v < 4; v++) {
                        buffer.pos(patch.xyz[v * 3] + dx, patch.xyz[v * 3 + 1], patch.xyz[v * 3 + 2])
                                .tex(patch.uv[v * 2], patch.uv[v * 2 + 1])
                                .lightmap(lightU, lightV)
                                .color(color, color, color, 255)
                                .endVertex();
                    }
                }
            }
            tessellator.draw();
        }

        GlStateManager.color(1F, 1F, 1F, 1F);
        if (lighting) GlStateManager.enableLighting();
    }

    // ------------------------------------------------------------ world light sampling

    private static int frontLight(World world, BlockPos core, EnumFacing facing, int lx, int ly) {
        int idx = cacheIndex(lx, ly);
        if (idx < 0) return sampleLight(world, core, facing, lx, ly, -1);
        int value = FRONT_CACHE[idx];
        if (value < 0) {
            value = sampleLight(world, core, facing, lx, ly, -1);
            FRONT_CACHE[idx] = value;
        }
        return value;
    }

    private static int backLight(World world, BlockPos core, EnumFacing facing, int lx, int ly) {
        int idx = cacheIndex(lx, ly);
        if (idx < 0) return sampleLight(world, core, facing, lx, ly, 1);
        int value = BACK_CACHE[idx];
        if (value < 0) {
            value = sampleLight(world, core, facing, lx, ly, 1);
            BACK_CACHE[idx] = value;
        }
        return value;
    }

    private static int cacheIndex(int lx, int ly) {
        if (lx < CACHE_X_MIN || lx > CACHE_X_MAX || ly < CACHE_Y_MIN || ly > CACHE_Y_MAX) return -1;
        return (lx - CACHE_X_MIN) * CACHE_Y_COUNT + (ly - CACHE_Y_MIN);
    }

    /** Packed combined light of the air cell adjacent to the door plane at local (lx, ly, layerZ). */
    private static int sampleLight(World world, BlockPos core, EnumFacing facing, int lx, int ly, int layerZ) {
        int wy = core.getY() + ly;
        if (wy < 0 || wy > 255) return 0;
        int wx = core.getX() + (int) Math.round(Facings.worldX(lx, layerZ, facing));
        int wz = core.getZ() + (int) Math.round(Facings.worldZ(lx, layerZ, facing));
        return world.getCombinedLight(new BlockPos(wx, wy, wz), 0);
    }

    private static int combineMax(int a, int b) {
        int block = Math.max(a & 0xFFFF, b & 0xFFFF);
        int sky = Math.max((a >>> 16) & 0xFFFF, (b >>> 16) & 0xFFFF);
        return (sky << 16) | block;
    }

    /**
     * Thin edge faces (leaf/mullion sides, trim edges, exposed outer frame edges) normally sample
     * the cell just outside that face in its normal direction. For the stacked leaves parked at an
     * end, the face looking into the open doorway therefore takes the light in that opening cell
     * rather than always borrowing the brighter front/back side. Only edge faces buried against
     * another opaque door cell fall back to the brighter adjacent side.
     */
    private static int edgeLight(World world, BlockPos core, EnumFacing facing, Patch patch,
                                 double dx, int fallbackCx, int fallbackCy) {
        if (patch.useNeighbor) {
            int ex = (int) Math.floor(patch.neighborX + dx + 0.5D + EPS);
            int ey = (int) Math.floor(patch.neighborY + EPS);
            int ez = (int) Math.floor(patch.neighborZ + 0.5D + EPS);
            int wy = core.getY() + ey;
            if (wy >= 0 && wy <= 255) {
                int wx = core.getX() + (int) Math.round(Facings.worldX(ex, ez, facing));
                int wz = core.getZ() + (int) Math.round(Facings.worldZ(ex, ez, facing));
                BlockPos sp = new BlockPos(wx, wy, wz);
                IBlockState state = world.getBlockState(sp);
                boolean opaqueDoor = state.getBlock() instanceof BlockDoorGeneric
                        && state.getValue(BlockDoorGeneric.OCCLUDES_LIGHT);
                if (!opaqueDoor) return world.getCombinedLight(sp, 0);
            }
        }
        return combineMax(
                frontLight(world, core, facing, fallbackCx, fallbackCy),
                backLight(world, core, facing, fallbackCx, fallbackCy));
    }

    // ------------------------------------------------------------ mesh construction

    private static Mesh buildMesh(DoorDecl d, ObjModel model) {
        List<GroupMesh> groups = new ArrayList<>();
        for (String groupName : model.groups()) {
            int leafIndex = -1;
            for (int i = 0; i < LEAF_IDS.length; i++) {
                if (groupName.startsWith("Leaf_" + LEAF_IDS[i] + "_")) {
                    leafIndex = i;
                    break;
                }
            }
            List<Patch> patches = new ArrayList<>();
            for (float[][] polygon : model.polygons(groupName)) addPolygon(patches, polygon);
            groups.add(new GroupMesh(groupName, leafIndex, d.anims.containsKey(groupName), patches));
        }
        return new Mesh(groups);
    }

    private static void addPolygon(List<Patch> out, float[][] face) {
        int n = face.length;
        float nx = face[0][5], ny = face[0][6], nz = face[0][7];
        boolean flat = true;
        for (int i = 1; i < n; i++) {
            if (Math.abs(face[i][5] - nx) > 1.0E-3F
                    || Math.abs(face[i][6] - ny) > 1.0E-3F
                    || Math.abs(face[i][7] - nz) > 1.0E-3F) {
                flat = false;
                break;
            }
        }
        int axis = 0;
        if (flat) {
            if (Math.abs(nz) > 0.999F) axis = 3;
            else if (Math.abs(nx) > 0.999F) axis = 1;
            else if (Math.abs(ny) > 0.999F) axis = 2;
        }
        if (n == 4 && axis != 0 && isGridRectangle(face, axis)) {
            subdivideRectangle(out, face, axis, nx, ny, nz);
        } else {
            addRawFace(out, face, flat, nx, ny, nz);
        }
    }

    private static boolean isGridRectangle(float[][] face, int axis) {
        float plane = planeCoord(face[0], axis);
        for (int i = 1; i < 4; i++) {
            if (Math.abs(planeCoord(face[i], axis) - plane) > 1.0E-3F) return false;
        }
        // Tangent axes: z face -> (x, y); x face -> (z, y); y face -> (x, z).
        float minU = Float.POSITIVE_INFINITY, maxU = Float.NEGATIVE_INFINITY;
        float minV = Float.POSITIVE_INFINITY, maxV = Float.NEGATIVE_INFINITY;
        for (float[] v : face) {
            float u = tangentU(v, axis), w = tangentV(v, axis);
            minU = Math.min(minU, u); maxU = Math.max(maxU, u);
            minV = Math.min(minV, w); maxV = Math.max(maxV, w);
        }
        if (maxU - minU < EPS || maxV - minV < EPS) return false;
        for (float[] v : face) {
            float u = tangentU(v, axis), w = tangentV(v, axis);
            boolean uMin = Math.abs(u - minU) < 1.0E-3F;
            boolean uMax = Math.abs(u - maxU) < 1.0E-3F;
            boolean vMin = Math.abs(w - minV) < 1.0E-3F;
            boolean vMax = Math.abs(w - maxV) < 1.0E-3F;
            if (!uMin && !uMax) return false;
            if (!vMin && !vMax) return false;
        }
        return true;
    }

    private static void subdivideRectangle(List<Patch> out, float[][] face, int axis,
                                           float nx, float ny, float nz) {
        float minU = Float.POSITIVE_INFINITY, maxU = Float.NEGATIVE_INFINITY;
        float minV = Float.POSITIVE_INFINITY, maxV = Float.NEGATIVE_INFINITY;
        for (float[] v : face) {
            minU = Math.min(minU, tangentU(v, axis)); maxU = Math.max(maxU, tangentU(v, axis));
            minV = Math.min(minV, tangentV(v, axis)); maxV = Math.max(maxV, tangentV(v, axis));
        }
        // Model cell boundaries: X at half-integers, Y and Z at integers. Only X and Y need
        // cuts inside the 1-block-deep door plane; Z spans stay within one cell layer.
        boolean cutU;
        boolean cutV;
        if (axis == 3) {            // Z face: u = x (half-integer cuts), v = y (integer cuts)
            cutU = true; cutV = true;
        } else if (axis == 1) {     // X face: u = z (no cuts), v = y (integer cuts)
            cutU = false; cutV = true;
        } else {                    // Y face: u = x (half-integer cuts), v = z (no cuts)
            cutU = true; cutV = false;
        }
        float[] us = cutU ? gridCuts(minU, maxU, true) : new float[]{minU, maxU};
        float[] vs = cutV ? gridCuts(minV, maxV, false) : new float[]{minV, maxV};
        float plane = planeCoord(face[0], axis);
        int side = SIDE_EDGE;
        if (axis == 3) side = nz < 0F ? SIDE_FRONT : SIDE_BACK;
        float shade = shadeForNormal(nx, ny, nz);

        for (int ui = 0; ui < us.length - 1; ui++) {
            float u0 = us[ui], u1 = us[ui + 1];
            for (int vi = 0; vi < vs.length - 1; vi++) {
                float v0 = vs[vi], v1 = vs[vi + 1];
                float[] xyz = new float[12];
                float[] uv = new float[8];
                float[] cornerU = {u0, u1, u1, u0};
                float[] cornerV = {v0, v0, v1, v1};
                float[] interpolated = new float[2];
                for (int c = 0; c < 4; c++) {
                    float u = cornerU[c], v = cornerV[c];
                    if (axis == 3) {
                        xyz[c * 3] = u; xyz[c * 3 + 1] = v; xyz[c * 3 + 2] = plane;
                    } else if (axis == 1) {
                        xyz[c * 3] = plane; xyz[c * 3 + 1] = v; xyz[c * 3 + 2] = u;
                    } else {
                        xyz[c * 3] = u; xyz[c * 3 + 1] = plane; xyz[c * 3 + 2] = v;
                    }
                    interpolateUv(face, axis, u, v, interpolated);
                    uv[c * 2] = interpolated[0];
                    uv[c * 2 + 1] = interpolated[1];
                }
                float uc = (u0 + u1) * 0.5F, vc = (v0 + v1) * 0.5F;
                float centerX, centerY, centerZ;
                if (axis == 3) {
                    centerX = uc; centerY = vc; centerZ = plane;
                } else if (axis == 1) {
                    centerX = plane; centerY = vc; centerZ = uc;
                } else {
                    centerX = uc; centerY = plane; centerZ = vc;
                }
                out.add(new Patch(xyz, uv, centerX, centerY, centerZ,
                        axis != 3, nx, ny, nz, shade, side));
            }
        }
    }

    private static float[] gridCuts(float min, float max, boolean halfOffset) {
        List<Float> cuts = new ArrayList<>();
        cuts.add(min);
        if (halfOffset) {
            int k = (int) Math.floor(min - 0.5D) + 1;
            for (; k + 0.5D < max - EPS; k++) cuts.add(k + 0.5F);
        } else {
            int k = (int) Math.floor(min + EPS) + 1;
            for (; k < max - EPS; k++) cuts.add((float) k);
        }
        cuts.add(max);
        float[] out = new float[cuts.size()];
        for (int i = 0; i < out.length; i++) out[i] = cuts.get(i);
        return out;
    }

    private static float planeCoord(float[] v, int axis) {
        return axis == 3 ? v[2] : axis == 1 ? v[0] : v[1];
    }

    private static float tangentU(float[] v, int axis) {
        return axis == 3 ? v[0] : axis == 1 ? v[2] : v[0];
    }

    private static float tangentV(float[] v, int axis) {
        return axis == 3 ? v[1] : axis == 1 ? v[1] : v[2];
    }

    /** Bilinear UV lookup inside the original quad via barycentric coordinates on its triangles. */
    private static void interpolateUv(float[][] face, int axis, float u, float v, float[] out) {
        if (baryUv(face, axis, 0, 1, 2, u, v, out)) return;
        if (baryUv(face, axis, 0, 2, 3, u, v, out)) return;
        out[0] = face[0][3];
        out[1] = face[0][4];
    }

    private static boolean baryUv(float[][] face, int axis, int ia, int ib, int ic,
                                  float u, float v, float[] out) {
        float x0 = tangentU(face[ia], axis), y0 = tangentV(face[ia], axis);
        float x1 = tangentU(face[ib], axis), y1 = tangentV(face[ib], axis);
        float x2 = tangentU(face[ic], axis), y2 = tangentV(face[ic], axis);
        float denom = (y1 - y2) * (x0 - x2) + (x2 - x1) * (y0 - y2);
        if (Math.abs(denom) < 1.0E-7F) return false;
        float w0 = ((y1 - y2) * (u - x2) + (x2 - x1) * (v - y2)) / denom;
        float w1 = ((y2 - y0) * (u - x2) + (x0 - x2) * (v - y2)) / denom;
        float w2 = 1F - w0 - w1;
        if (w0 < -1.0E-3F || w1 < -1.0E-3F || w2 < -1.0E-3F) return false;
        out[0] = w0 * face[ia][3] + w1 * face[ib][3] + w2 * face[ic][3];
        out[1] = w0 * face[ia][4] + w1 * face[ib][4] + w2 * face[ic][4];
        return true;
    }

    /** Fallback for triangle caps and curved cylinder strips: one flat lit patch per polygon. */
    private static void addRawFace(List<Patch> out, float[][] face, boolean flat,
                                   float nx, float ny, float nz) {
        int n = face.length;
        float[] xyz = new float[12];
        float[] uv = new float[8];
        float avgX = 0F, avgY = 0F, avgZ = 0F;
        float avgNx = 0F, avgNy = 0F, avgNz = 0F;
        for (int c = 0; c < 4; c++) {
            float[] src = face[Math.min(c, n - 1)];
            xyz[c * 3] = src[0]; xyz[c * 3 + 1] = src[1]; xyz[c * 3 + 2] = src[2];
            if (c < n) {
                avgX += src[0]; avgY += src[1]; avgZ += src[2];
                avgNx += src[5]; avgNy += src[6]; avgNz += src[7];
            }
            uv[c * 2] = src[3]; uv[c * 2 + 1] = src[4];
        }
        avgX /= n; avgY /= n; avgZ /= n;
        float len = (float) Math.sqrt(avgNx * avgNx + avgNy * avgNy + avgNz * avgNz);
        if (len > 1.0E-5F) { avgNx /= len; avgNy /= len; avgNz /= len; }
        int side = SIDE_EDGE;
        if (flat) {
            if (nz < -0.999F) side = SIDE_FRONT;
            else if (nz > 0.999F) side = SIDE_BACK;
        }
        float shade = shadeForNormal(flat ? nx : avgNx, flat ? ny : avgNy, flat ? nz : avgNz);
        out.add(new Patch(xyz, uv, avgX, avgY, avgZ, false, 0F, 0F, 0F, shade, side));
    }

    /** Vanilla-style directional face shade for the fixed-function replacement path. */
    private static float shadeForNormal(float nx, float ny, float nz) {
        float ax = Math.abs(nx), ay = Math.abs(ny), az = Math.abs(nz);
        if (ay >= ax && ay >= az) return ny >= 0F ? 1.0F : 0.5F;
        if (az >= ax) return 0.8F;
        return 0.6F;
    }

    // ------------------------------------------------------------ data

    private static final class Mesh {
        final List<GroupMesh> groups;

        Mesh(List<GroupMesh> groups) {
            this.groups = groups;
        }
    }

    private static final class GroupMesh {
        final String name;
        final int leafIndex;
        final boolean animated;
        final List<Patch> patches;

        GroupMesh(String name, int leafIndex, boolean animated, List<Patch> patches) {
            this.name = name;
            this.leafIndex = leafIndex;
            this.animated = animated;
            this.patches = patches;
        }
    }

    private static final class Patch {
        final float[] xyz;          // 4 corners x 3
        final float[] uv;           // 4 corners x 2 (already V-flipped like ObjModel)
        final float centerX, centerY, centerZ;
        /** Edge faces: sample point just outside the face along its normal; cell derived at render. */
        final boolean useNeighbor;
        final float neighborX, neighborY, neighborZ;
        final float shade;
        final int side;

        Patch(float[] xyz, float[] uv, float centerX, float centerY, float centerZ,
              boolean useNeighbor, float nx, float ny, float nz, float shade, int side) {
            this.xyz = xyz;
            this.uv = uv;
            this.centerX = centerX;
            this.centerY = centerY;
            this.centerZ = centerZ;
            this.useNeighbor = useNeighbor;
            if (useNeighbor) {
                this.neighborX = centerX + nx * 0.08F;
                this.neighborY = centerY + ny * 0.08F;
                this.neighborZ = centerZ + nz * 0.08F;
            } else {
                this.neighborX = centerX;
                this.neighborY = centerY;
                this.neighborZ = centerZ;
            }
            this.shade = shade;
            this.side = side;
        }
    }
}
