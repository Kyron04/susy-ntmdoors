// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.door;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Builds the Roller Curtin tile-door model for any whole width and height.
 *
 * <p>The base door is 3x3 blocks and extends by one block across and above (3..12 each way). The
 * geometry is authored in the preview workshop's curtain space (1 unit = 1 block, front = +Z) and
 * emitted in the mod's door-model space (origin = bottom centre of the core cell, front = -Z).
 * The door always stays centred on its own footprint, so even widths put the pull handle across
 * the seam between the two middle blocks and odd widths put it on the middle block.</p>
 *
 * <p>Only outward faces that can actually be seen are built; the face list matches the optimised
 * preview model (base 3x3: 54 objects / 442 triangles). Slat count is chosen so the slats evenly
 * fill the curtain height at the base pitch (14 slats at 3 high, 19 at 4, 24 at 5, 30 at 6 ...)
 * with the same 0.032 gap; the slat height absorbs the remainder so the rows stay uniform.</p>
 *
 * <p>Groups: {@code Frame} (header + guide channels), {@code Fascia}, {@code Seal} (dark guide
 * linings), {@code Curtain_Core}, {@code Curtain_Slats}, {@code Curtain_Lips}, {@code Curtain_Rail}
 * and {@code Curtain_Handle}. The five {@code Curtain_*} groups are the moving panel.</p>
 */
public final class RollerCurtinGeometry {

    public static final int MIN_SIZE = 3;
    public static final int MAX_WIDTH = 12;
    public static final int MAX_HEIGHT = 12;
    /** Slats on the 3x3 base door; the same pitch is the density reference for taller doors. */
    public static final int BASE_SLAT_COUNT = 14;

    /** Moving model groups; they share the roll-up translation and the top clip. */
    public static final String[] MOVING_GROUPS = {
            "Curtain_Core", "Curtain_Slats", "Curtain_Lips", "Curtain_Rail", "Curtain_Handle"
    };

    private static final double HEADER_HEIGHT = 0.16;
    private static final double RAIL_HEIGHT = 0.20;
    private static final double SLAT_GAP = 0.032;
    private static final double SLAT_LIP = 0.032;
    private static final double LIP_DEPTH = 0.02;
    private static final double EDGE_GUIDE = 0.0625;
    private static final double EDGE_SEAL = 0.0225;
    private static final double FRAME_BACK = 0.15;
    private static final double GUIDE_FRONT = 0.345;
    private static final double HEADER_FRONT = 0.36;
    private static final double SLAT_Z0 = 0.20;
    private static final double SLAT_Z1 = 0.30;
    private static final double SEAL_BACK = 0.16;
    private static final double FLANGE_Z0 = 0.12;
    private static final double RAIL_SHEET = 0.022;
    private static final double BASE_SPAN = 3 - HEADER_HEIGHT - RAIL_HEIGHT;
    private static final double BASE_SLAT_PITCH = (BASE_SPAN + SLAT_GAP) / BASE_SLAT_COUNT;

    private RollerCurtinGeometry() {
    }

    /** Clamps a requested width to the supported range. */
    public static int clampWidth(int width) {
        return Math.max(MIN_SIZE, Math.min(MAX_WIDTH, width));
    }

    /** Clamps a requested height to the supported range. */
    public static int clampHeight(int height) {
        return Math.max(MIN_SIZE, Math.min(MAX_HEIGHT, height));
    }

    /** Lowest footprint column of a door of the given width, relative to the core cell column. */
    public static int minX(int width) {
        return -((clampWidth(width) - 1) / 2);
    }

    /** Highest footprint column of a door of the given width, relative to the core cell column. */
    public static int maxX(int width) {
        return minX(width) + clampWidth(width) - 1;
    }

    /** Number of slats for a door of the given height. */
    public static int slatCount(int height) {
        double span = clampHeight(height) - HEADER_HEIGHT - RAIL_HEIGHT;
        return Math.max(1, (int) Math.round((span + SLAT_GAP) / BASE_SLAT_PITCH));
    }

    /**
     * Roll-up travel: the curtain rises by its opening height so the bottom rail with the pull
     * handle comes to rest directly under the header instead of disappearing past the door top.
     */
    public static double travel(int height) {
        return clampHeight(height) - HEADER_HEIGHT - RAIL_HEIGHT;
    }

    /** Underside of the header; the rolled-up curtain is clipped here and the rail rests against it. */
    public static double clipTop(int height) {
        return clampHeight(height) - HEADER_HEIGHT;
    }

    /** Builds the Wavefront OBJ text for a door of the given width and height. */
    public static String buildObj(int width, int height) {
        int w = clampWidth(width);
        int h = clampHeight(height);
        double halfW = w / 2.0;
        double doorTop = h;
        double headerBottom = doorTop - HEADER_HEIGHT;
        double slatBottom = RAIL_HEIGHT;
        double slatTop = headerBottom;
        double curtainSpan = slatTop - slatBottom;
        int slats = slatCount(h);
        double slatPitch = (curtainSpan + SLAT_GAP) / slats;
        double slatHeight = slatPitch - SLAT_GAP;
        double slatX = halfW - EDGE_GUIDE - EDGE_SEAL;
        double guideInner = halfW - EDGE_GUIDE;
        double fasciaX = halfW - 0.06;
        double fasciaY0 = headerBottom + 0.012;
        double fasciaY1 = doorTop - 0.028;
        double fasciaZ1 = HEADER_FRONT + 0.025;

        Map<String, List<double[]>> groups = new LinkedHashMap<>();
        // Frame: top header beam and the two 1 px guide channels.
        List<double[]> frame = group(groups, "Frame");
        frame.add(zFace(-halfW, halfW, headerBottom, doorTop, HEADER_FRONT, 1));
        frame.add(zFace(-halfW, halfW, headerBottom, doorTop, FRAME_BACK, -1));
        frame.add(yFace(doorTop, -halfW, halfW, FRAME_BACK, HEADER_FRONT, 1));
        frame.add(yFace(headerBottom, -halfW, halfW, FRAME_BACK, HEADER_FRONT, -1));
        frame.add(xFace(-halfW, headerBottom, doorTop, FRAME_BACK, HEADER_FRONT, -1));
        frame.add(xFace(halfW, headerBottom, doorTop, FRAME_BACK, HEADER_FRONT, 1));

        // Inset trim panel on the header front; its back face rests on the header.
        List<double[]> fascia = group(groups, "Fascia");
        fascia.add(zFace(-fasciaX, fasciaX, fasciaY0, fasciaY1, fasciaZ1, 1));
        fascia.add(yFace(fasciaY1, -fasciaX, fasciaX, HEADER_FRONT, fasciaZ1, 1));
        fascia.add(yFace(fasciaY0, -fasciaX, fasciaX, HEADER_FRONT, fasciaZ1, -1));
        fascia.add(xFace(-fasciaX, fasciaY0, fasciaY1, HEADER_FRONT, fasciaZ1, -1));
        fascia.add(xFace(fasciaX, fasciaY0, fasciaY1, HEADER_FRONT, fasciaZ1, 1));

        List<double[]> seal = group(groups, "Seal");
        for (int side = 1; side >= -1; side -= 2) {
            double gx0 = Math.min(side * guideInner, side * halfW);
            double gx1 = Math.max(side * guideInner, side * halfW);
            frame.add(zFace(gx0, gx1, 0.0, headerBottom, GUIDE_FRONT, 1));
            frame.add(zFace(gx0, gx1, 0.0, headerBottom, FRAME_BACK, -1));
            frame.add(xFace(side * halfW, 0.0, headerBottom, FRAME_BACK, GUIDE_FRONT, side));
            frame.add(xFace(side * guideInner, 0.0, headerBottom, FRAME_BACK, GUIDE_FRONT, -side));
            frame.add(yFace(0.0, gx0, gx1, FRAME_BACK, GUIDE_FRONT, -1));

            double sx0 = Math.min(side * slatX, side * guideInner);
            double sx1 = Math.max(side * slatX, side * guideInner);
            seal.add(zFace(sx0, sx1, slatBottom, slatTop, SLAT_Z1, 1));
            seal.add(zFace(sx0, sx1, slatBottom, slatTop, SEAL_BACK, -1));
            seal.add(xFace(side * slatX, slatBottom, slatTop, SEAL_BACK, SLAT_Z1, -side));
            seal.add(yFace(slatBottom, sx0, sx1, SEAL_BACK, SLAT_Z1, -1));
        }

        // Dark inner core sheet: only its front and back faces show through the slat gaps.
        List<double[]> core = group(groups, "Curtain_Core");
        core.add(zFace(-slatX, slatX, slatBottom, slatTop, 0.255, 1));
        core.add(zFace(-slatX, slatX, slatBottom, slatTop, 0.245, -1));

        List<double[]> bodies = group(groups, "Curtain_Slats");
        List<double[]> lips = group(groups, "Curtain_Lips");
        for (int i = 0; i < slats; i++) {
            double yb = slatBottom + i * slatPitch;
            double yt = yb + slatHeight;
            double collar = yt - SLAT_LIP;
            boolean topVisible = i < slats - 1;
            bodies.add(yFace(yb, -slatX, slatX, SLAT_Z0, SLAT_Z1, -1));
            bodies.add(zFace(-slatX, slatX, yb, collar, SLAT_Z1, 1));
            bodies.add(zFace(-slatX, slatX, yb, collar, SLAT_Z0, -1));
            if (topVisible) bodies.add(yFace(yt, -slatX, slatX, SLAT_Z0, SLAT_Z1, 1));

            lips.add(zFace(-slatX, slatX, collar, yt, SLAT_Z1 + LIP_DEPTH, 1));
            lips.add(yFace(collar, -slatX, slatX, SLAT_Z1, SLAT_Z1 + LIP_DEPTH, -1));
            lips.add(xFace(-slatX, collar, yt, SLAT_Z1, SLAT_Z1 + LIP_DEPTH, -1));
            lips.add(xFace(slatX, collar, yt, SLAT_Z1, SLAT_Z1 + LIP_DEPTH, 1));
            if (topVisible) lips.add(yFace(yt, -slatX, slatX, SLAT_Z1, SLAT_Z1 + LIP_DEPTH, 1));

            lips.add(zFace(-slatX, slatX, collar, yt, SLAT_Z0 - LIP_DEPTH, -1));
            lips.add(yFace(collar, -slatX, slatX, SLAT_Z0 - LIP_DEPTH, SLAT_Z0, -1));
            if (topVisible) lips.add(yFace(yt, -slatX, slatX, SLAT_Z0 - LIP_DEPTH, SLAT_Z0, 1));
        }

        // Bottom rail: bent front sheet and the inward flange.
        List<double[]> rail = group(groups, "Curtain_Rail");
        double railFrontZ = SLAT_Z1 + RAIL_SHEET;
        rail.add(zFace(-slatX, slatX, 0.0, RAIL_HEIGHT, railFrontZ, 1));
        rail.add(zFace(-slatX, slatX, 0.0, RAIL_HEIGHT, SLAT_Z1, -1));
        rail.add(yFace(RAIL_HEIGHT, -slatX, slatX, SLAT_Z1, railFrontZ, 1));
        rail.add(yFace(0.0, -slatX, slatX, SLAT_Z1, railFrontZ, -1));
        rail.add(xFace(-slatX, 0.0, RAIL_HEIGHT, SLAT_Z1, railFrontZ, -1));
        rail.add(xFace(slatX, 0.0, RAIL_HEIGHT, SLAT_Z1, railFrontZ, 1));
        rail.add(yFace(RAIL_SHEET, -slatX, slatX, FLANGE_Z0, SLAT_Z1, 1));
        rail.add(yFace(0.0, -slatX, slatX, FLANGE_Z0, SLAT_Z1, -1));
        rail.add(zFace(-slatX, slatX, 0.0, RAIL_SHEET, FLANGE_Z0, -1));
        rail.add(xFace(-slatX, 0.0, RAIL_SHEET, FLANGE_Z0, SLAT_Z1, -1));
        rail.add(xFace(slatX, 0.0, RAIL_SHEET, FLANGE_Z0, SLAT_Z1, 1));

        // Pull handle centred on the door (x = 0): middle block for odd widths, block seam for even.
        List<double[]> handle = group(groups, "Curtain_Handle");
        double hy0 = 0.085;
        double hy1 = 0.135;
        double barZ0 = railFrontZ + 0.043;
        double barZ1 = railFrontZ + 0.083;
        handle.add(zFace(-0.17, 0.17, hy0, hy1, barZ1, 1));
        handle.add(zFace(-0.17, 0.17, hy0, hy1, barZ0, -1));
        handle.add(yFace(hy1, -0.17, 0.17, barZ0, barZ1, 1));
        handle.add(yFace(hy0, -0.17, 0.17, barZ0, barZ1, -1));
        handle.add(xFace(-0.17, hy0, hy1, barZ0, barZ1, -1));
        handle.add(xFace(0.17, hy0, hy1, barZ0, barZ1, 1));
        for (int post = 0; post < 2; post++) {
            double px0 = post == 0 ? 0.12 : -0.17;
            double px1 = post == 0 ? 0.17 : -0.12;
            handle.add(yFace(hy1, px0, px1, railFrontZ, barZ0, 1));
            handle.add(yFace(hy0, px0, px1, railFrontZ, barZ0, -1));
            handle.add(xFace(px0, hy0, hy1, railFrontZ, barZ0, -1));
            handle.add(xFace(px1, hy0, hy1, railFrontZ, barZ0, 1));
        }

        double cx = (minX(w) + maxX(w)) / 2.0;
        return emit(groups, cx);
    }

    private static List<double[]> group(Map<String, List<double[]>> groups, String name) {
        List<double[]> list = groups.get(name);
        if (list == null) {
            list = new ArrayList<>();
            groups.put(name, list);
        }
        return list;
    }

    // ---- outward-facing quads in preview space (front = +Z), counter-clockwise from outside ----

    private static double[] zFace(double x0, double x1, double y0, double y1, double z, int sign) {
        return sign > 0
                ? corners(x0, y0, z, x1, y0, z, x1, y1, z, x0, y1, z)
                : corners(x1, y0, z, x0, y0, z, x0, y1, z, x1, y1, z);
    }

    private static double[] xFace(double x, double y0, double y1, double z0, double z1, int sign) {
        return sign > 0
                ? corners(x, y0, z1, x, y0, z0, x, y1, z0, x, y1, z1)
                : corners(x, y0, z0, x, y0, z1, x, y1, z1, x, y1, z0);
    }

    private static double[] yFace(double y, double x0, double x1, double z0, double z1, int sign) {
        return sign > 0
                ? corners(x0, y, z1, x1, y, z1, x1, y, z0, x0, y, z0)
                : corners(x0, y, z0, x1, y, z0, x1, y, z1, x0, y, z1);
    }

    private static double[] corners(double... values) {
        return values;
    }

    /**
     * Emits the quads as OBJ text. Each quad is moved to the door centre offset {@code cx}, mirrored
     * across Z (the mod's door models face -Z), has its winding reversed back to outward-facing and
     * gets flat normals plus the world-aligned (16 px per block) UV projection.
     */
    private static String emit(Map<String, List<double[]>> groups, double cx) {
        StringBuilder out = new StringBuilder("# Roller Curtin tile door model\n");
        int index = 0;
        for (Map.Entry<String, List<double[]>> entry : groups.entrySet()) {
            out.append("o ").append(entry.getKey()).append('\n');
            for (double[] q : entry.getValue()) {
                double[][] p = new double[4][3];
                int[] order = {0, 3, 2, 1};
                for (int i = 0; i < 4; i++) {
                    int s = order[i] * 3;
                    p[i][0] = q[s] + cx;
                    p[i][1] = q[s + 1];
                    p[i][2] = -q[s + 2];
                }
                double ux = p[1][0] - p[0][0], uy = p[1][1] - p[0][1], uz = p[1][2] - p[0][2];
                double vx = p[2][0] - p[0][0], vy = p[2][1] - p[0][1], vz = p[2][2] - p[0][2];
                double nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
                double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (len > 0.0) {
                    nx /= len;
                    ny /= len;
                    nz /= len;
                }
                double ax = Math.abs(nx), ay = Math.abs(ny), az = Math.abs(nz);
                for (double[] v : p) {
                    out.append("v ").append(num(v[0])).append(' ').append(num(v[1])).append(' ')
                            .append(num(v[2])).append('\n');
                }
                for (double[] v : p) {
                    double tu;
                    double tv;
                    if (az >= ax && az >= ay) {
                        tu = v[0];
                        tv = v[1];
                    } else if (ax >= ay) {
                        tu = v[2];
                        tv = v[1];
                    } else {
                        tu = v[0];
                        tv = v[2];
                    }
                    out.append("vt ").append(num(tu)).append(' ').append(num(tv)).append('\n');
                }
                for (int i = 0; i < 4; i++) {
                    out.append("vn ").append(num(nx)).append(' ').append(num(ny)).append(' ')
                            .append(num(nz)).append('\n');
                }
                int a = index + 1, b = index + 2, c = index + 3, d = index + 4;
                out.append("f ").append(a).append('/').append(a).append('/').append(a).append(' ')
                        .append(b).append('/').append(b).append('/').append(b).append(' ')
                        .append(c).append('/').append(c).append('/').append(c).append('\n');
                out.append("f ").append(a).append('/').append(a).append('/').append(a).append(' ')
                        .append(c).append('/').append(c).append('/').append(c).append(' ')
                        .append(d).append('/').append(d).append('/').append(d).append('\n');
                index += 4;
            }
        }
        return out.toString();
    }

    private static String num(double value) {
        if (value == 0.0) return "0";
        return String.format(Locale.ROOT, "%.6f", value);
    }
}
