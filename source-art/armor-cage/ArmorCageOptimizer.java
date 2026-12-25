// SPDX-License-Identifier: GPL-3.0-only
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Removes opaque triangles that are never the frontmost visible surface of an armor-cage model.
 *
 * <p>The runtime Armor Cage OBJ renders its shell with face culling disabled, so a triangle can
 * only be removed without changing appearance when every sight line to it is blocked by another
 * opaque triangle. The optimizer software-rasterises the model from several hundred exterior,
 * close-up and chamber-interior cameras at 512 and 768 pixel resolution and records the frontmost
 * triangle at every pixel. A later scan restores any previously hidden triangle that becomes
 * visible, so the kept set is the union of all scanned views. Glass groups are never removed and
 * never occlude opaque geometry. After visibility culling, flat coplanar regions are retriangulated
 * more efficiently with the same boundary vertices, UVs and normals.</p>
 *
 * <p>Usage: {@code java ArmorCageOptimizer <in.obj> <out.obj> <cage|wall|ramp> <header>}</p>
 */
public final class ArmorCageOptimizer {

    private static final class Tri {
        int id;
        String group;
        double[][] p = new double[3][];
        double[][] vt = new double[3][];
        double[][] vn = new double[3][];
        boolean glass;
    }

    private static final class View {
        final double[] eye;
        final double[] target;
        final double fov;

        View(double[] eye, double[] target, double fov) {
            this.eye = eye;
            this.target = target;
            this.fov = fov;
        }
    }

    private static final double[] CAGE_TARGET = {0.0, 2.5, 0.0};
    private static final List<Tri> tris = new ArrayList<>();
    private static final List<String> groupOrder = new ArrayList<>();
    private static double[] target = CAGE_TARGET;
    private static double viewScale = 1.0;

    private static double[] zBuf = new double[0];
    private static int[] idBuf = new int[0];

    private ArmorCageOptimizer() {
    }

    private static void load(String path) throws IOException {
        List<double[]> vs = new ArrayList<>();
        List<double[]> vts = new ArrayList<>();
        List<double[]> vns = new ArrayList<>();
        List<String> faceGroups = new ArrayList<>();
        List<int[][]> faceIndices = new ArrayList<>();
        String currentGroup = "default";

        for (String raw : Files.readAllLines(Paths.get(path), StandardCharsets.UTF_8)) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] tokens = line.split("\\s+");
            switch (tokens[0]) {
                case "v":
                    vs.add(new double[]{Double.parseDouble(tokens[1]), Double.parseDouble(tokens[2]),
                            Double.parseDouble(tokens[3])});
                    break;
                case "vt":
                    vts.add(new double[]{Double.parseDouble(tokens[1]),
                            tokens.length > 2 ? Double.parseDouble(tokens[2]) : 0.0});
                    break;
                case "vn":
                    vns.add(new double[]{Double.parseDouble(tokens[1]), Double.parseDouble(tokens[2]),
                            Double.parseDouble(tokens[3])});
                    break;
                case "g":
                    currentGroup = tokens.length > 1 ? tokens[1] : "default";
                    if (!groupOrder.contains(currentGroup)) {
                        groupOrder.add(currentGroup);
                    }
                    break;
                case "f":
                    if (tokens.length != 4) {
                        throw new IOException("Expected triangulated OBJ, got: " + line);
                    }
                    int[][] indices = new int[3][3];
                    for (int k = 0; k < 3; k++) {
                        String[] parts = tokens[k + 1].split("/", -1);
                        indices[k][0] = Integer.parseInt(parts[0]) - 1;
                        indices[k][1] = parts.length > 1 && !parts[1].isEmpty()
                                ? Integer.parseInt(parts[1]) - 1 : -1;
                        indices[k][2] = parts.length > 2 && !parts[2].isEmpty()
                                ? Integer.parseInt(parts[2]) - 1 : -1;
                    }
                    faceGroups.add(currentGroup);
                    faceIndices.add(indices);
                    break;
                default:
                    break;
            }
        }

        for (int i = 0; i < faceIndices.size(); i++) {
            Tri tri = new Tri();
            tri.id = i;
            tri.group = faceGroups.get(i);
            for (int k = 0; k < 3; k++) {
                tri.p[k] = vs.get(faceIndices.get(i)[k][0]);
                int ti = faceIndices.get(i)[k][1];
                int ni = faceIndices.get(i)[k][2];
                tri.vt[k] = ti >= 0 ? vts.get(ti) : new double[]{0.0, 0.0};
                tri.vn[k] = ni >= 0 ? vns.get(ni) : new double[]{0.0, 1.0, 0.0};
            }
            tri.glass = tri.group.toLowerCase(Locale.ROOT).contains("glass");
            tris.add(tri);
        }
    }

    private static double[] sub(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2],
                a[0] * b[1] - a[1] * b[0]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] norm(double[] a) {
        double len = Math.sqrt(dot(a, a));
        if (len < 1e-12) {
            return new double[]{0.0, 1.0, 0.0};
        }
        return new double[]{a[0] / len, a[1] / len, a[2] / len};
    }

    /** Renders one view; pixels are filled with the nearest opaque triangle id. */
    private static boolean[] render(double[] eye, double[] viewTarget, double fovDeg, int w, int h) {
        if (zBuf.length != w * h) {
            zBuf = new double[w * h];
            idBuf = new int[w * h];
        }
        Arrays.fill(zBuf, Double.NEGATIVE_INFINITY);
        Arrays.fill(idBuf, -1);

        double[] fwd = norm(sub(viewTarget, eye));
        double[] up = Math.abs(fwd[1]) > 0.98 ? new double[]{0.0, 0.0, 1.0} : new double[]{0.0, 1.0, 0.0};
        double[] right = norm(cross(fwd, up));
        double[] trueUp = cross(right, fwd);
        double focal = (h * 0.5) / Math.tan(Math.toRadians(fovDeg) * 0.5);
        double cx = w * 0.5;
        double cy = h * 0.5;
        double[] sx = new double[3];
        double[] sy = new double[3];
        double[] iz = new double[3];

        for (Tri tri : tris) {
            if (tri.glass) {
                continue;
            }
            boolean inFront = true;
            for (int k = 0; k < 3; k++) {
                double rx = tri.p[k][0] - eye[0];
                double ry = tri.p[k][1] - eye[1];
                double rz = tri.p[k][2] - eye[2];
                double xc = rx * right[0] + ry * right[1] + rz * right[2];
                double yc = rx * trueUp[0] + ry * trueUp[1] + rz * trueUp[2];
                double zc = rx * fwd[0] + ry * fwd[1] + rz * fwd[2];
                if (zc < 0.03) {
                    inFront = false;
                    break;
                }
                sx[k] = cx + focal * xc / zc;
                sy[k] = cy - focal * yc / zc;
                iz[k] = 1.0 / zc;
            }
            if (!inFront) {
                continue;
            }
            double minX = Math.min(sx[0], Math.min(sx[1], sx[2]));
            double maxX = Math.max(sx[0], Math.max(sx[1], sx[2]));
            double minY = Math.min(sy[0], Math.min(sy[1], sy[2]));
            double maxY = Math.max(sy[0], Math.max(sy[1], sy[2]));
            int x0 = Math.max(0, (int) Math.floor(minX));
            int x1 = Math.min(w - 1, (int) Math.ceil(maxX));
            int y0 = Math.max(0, (int) Math.floor(minY));
            int y1 = Math.min(h - 1, (int) Math.ceil(maxY));
            if (x0 > x1 || y0 > y1) {
                continue;
            }
            double area = (sx[1] - sx[0]) * (sy[2] - sy[0]) - (sy[1] - sy[0]) * (sx[2] - sx[0]);
            if (Math.abs(area) < 1e-12) {
                continue;
            }
            double invArea = 1.0 / area;
            for (int y = y0; y <= y1; y++) {
                double py = y + 0.5;
                int row = y * w;
                for (int x = x0; x <= x1; x++) {
                    double px = x + 0.5;
                    double w0 = ((sx[1] - px) * (sy[2] - py) - (sy[1] - py) * (sx[2] - px)) * invArea;
                    if (w0 < 0.0) {
                        continue;
                    }
                    double w1 = ((sx[2] - px) * (sy[0] - py) - (sy[2] - py) * (sx[0] - px)) * invArea;
                    if (w1 < 0.0) {
                        continue;
                    }
                    double w2 = 1.0 - w0 - w1;
                    if (w2 < 0.0) {
                        continue;
                    }
                    double z = w0 * iz[0] + w1 * iz[1] + w2 * iz[2];
                    int pixel = row + x;
                    if (z > zBuf[pixel]) {
                        zBuf[pixel] = z;
                        idBuf[pixel] = tri.id;
                    }
                }
            }
        }

        boolean[] seen = new boolean[tris.size()];
        for (int id : idBuf) {
            if (id >= 0) {
                seen[id] = true;
            }
        }
        return seen;
    }

    /** Maps a preview camera coordinate into the current profile's scaled space. */
    private static double[] point(double[] cagePoint) {
        return new double[]{
                target[0] + (cagePoint[0] - CAGE_TARGET[0]) * viewScale,
                target[1] + (cagePoint[1] - CAGE_TARGET[1]) * viewScale,
                target[2] + (cagePoint[2] - CAGE_TARGET[2]) * viewScale
        };
    }

    private static double[] orbit(double radius, double azimuthDegrees, double elevationDegrees) {
        double az = Math.toRadians(azimuthDegrees);
        double el = Math.toRadians(elevationDegrees);
        double r = radius * viewScale;
        return new double[]{
                target[0] + r * Math.cos(el) * Math.cos(az),
                target[1] + r * Math.sin(el),
                target[2] + r * Math.cos(el) * Math.sin(az)
        };
    }

    private static void addInterior(List<View> views, double[][] cagePoints) {
        double[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1},
                {1, 1, 1}, {1, 1, -1}, {1, -1, 1}, {1, -1, -1},
                {-1, 1, 1}, {-1, 1, -1}, {-1, -1, 1}, {-1, -1, -1}};
        for (double[] cagePoint : cagePoints) {
            double[] eye = point(cagePoint);
            for (double[] d : dirs) {
                views.add(new View(eye, new double[]{eye[0] + d[0], eye[1] + d[1], eye[2] + d[2]}, 75.0));
            }
        }
    }

    private static List<View> viewsA() {
        List<View> views = new ArrayList<>();
        double[] radii = {3.2, 5.0, 8.0};
        for (double r : radii) {
            for (int ai = 0; ai < 24; ai++) {
                for (int ei = -4; ei <= 6; ei++) {
                    views.add(new View(orbit(r, ai * 15.0, ei * 15.0), target, 55.0));
                }
            }
        }
        double[][] close = {
                {0, 2.4, -4.0}, {0, 2.4, 4.0}, {4.0, 2.4, 0}, {-4.0, 2.4, 0},
                {0, 4.4, 0}, {0, 0.6, 0}, {2.8, 1.2, 2.8}, {-2.8, 1.2, 2.8},
                {2.8, 1.2, -2.8}, {-2.8, 1.2, -2.8}, {2.5, 4.2, -2.5}, {-2.5, 4.2, -2.5},
                {0, 4.8, -2.2}, {0, 4.8, 2.2}, {2.2, 4.8, 0}, {-2.2, 4.8, 0}
        };
        for (double[] p : close) {
            views.add(new View(point(p), target, 65.0));
        }
        addInterior(views, new double[][]{
                {0, 2.3, 0}, {0, 2.3, 0.5}, {0, 2.3, -0.5}, {0.6, 2.3, 0}, {-0.6, 2.3, 0},
                {0, 1.3, 0}, {0, 3.6, 0}, {0, 4.2, 0}, {0, 0.6, 0}
        });
        return views;
    }

    private static List<View> viewsB() {
        List<View> views = new ArrayList<>();
        double[] radii = {2.8, 4.2, 6.5, 11.0};
        for (double r : radii) {
            for (int ai = 0; ai < 32; ai++) {
                double az = (ai + 0.37) * 360.0 / 32.0;
                for (int ei = 0; ei < 13; ei++) {
                    double el = -75.0 + ei * 165.0 / 12.0;
                    views.add(new View(orbit(r, az, el), target, 55.0));
                }
            }
        }
        double[][] extra = {
                {0.0, 2.4, -2.6}, {0.0, 2.4, 2.6}, {2.6, 2.4, 0.0}, {-2.6, 2.4, 0.0},
                {1.9, 1.8, -1.9}, {-1.9, 1.8, -1.9}, {1.9, 3.3, -1.9}, {-1.9, 3.3, -1.9},
                {0.0, 5.8, 0.0}, {0.0, -0.8, 0.0}, {1.8, 0.2, -2.0}, {-1.8, 0.2, -2.0},
                {2.3, 0.7, 1.6}, {-2.3, 0.7, 1.6}, {0.0, 0.2, 2.8}, {0.0, 5.2, -1.6}
        };
        for (double[] p : extra) {
            views.add(new View(point(p), target, 68.0));
        }
        addInterior(views, new double[][]{
                {0, 2.3, 0}, {0, 2.3, 0.55}, {0, 2.3, 0.85}, {0, 2.3, -0.55}, {0, 2.3, -0.85},
                {0.6, 2.3, 0}, {0.85, 2.3, 0}, {-0.6, 2.3, 0}, {-0.85, 2.3, 0},
                {0, 1.3, 0}, {0, 1.8, 0}, {0, 2.8, 0}, {0, 3.4, 0}, {0, 4.0, 0}, {0, 0.7, 0},
                {0.45, 2.1, -0.5}, {-0.45, 2.1, -0.5}, {0.45, 2.6, 0.5}, {-0.45, 2.6, 0.5}
        });
        return views;
    }

    private static List<View> viewsC() {
        List<View> views = new ArrayList<>();
        double[] radii = {3.5, 6.0, 10.0, 14.0};
        for (double r : radii) {
            for (int ai = 0; ai < 20; ai++) {
                double az = (ai + 0.61) * 360.0 / 20.0;
                for (int ei = 0; ei < 9; ei++) {
                    double el = -80.0 + ei * 160.0 / 8.0;
                    views.add(new View(orbit(r, az, el), target, 55.0));
                }
            }
        }
        double[][] extra = {
                {0.3, 2.6, -2.4}, {-0.3, 2.1, 2.4}, {2.4, 2.7, 0.2}, {-2.4, 1.9, -0.2},
                {1.6, 1.1, -1.7}, {-1.7, 3.9, 1.5}, {1.2, 5.5, 0.0}, {0.0, -0.5, 1.8},
                {1.9, 0.1, 1.9}, {-1.9, 4.8, -1.9}
        };
        for (double[] p : extra) {
            views.add(new View(point(p), target, 70.0));
        }
        addInterior(views, new double[][]{
                {0, 2.25, 0}, {0, 2.25, 0.45}, {0, 2.25, -0.45}, {0.5, 2.25, 0}, {-0.5, 2.25, 0},
                {0, 1.4, 0}, {0, 3.5, 0}, {0, 4.3, 0}, {0, 0.6, 0}, {0.35, 2.6, 0.65}, {-0.35, 1.9, -0.65}
        });
        return views;
    }

    private static List<View> viewsD() {
        List<View> views = new ArrayList<>();
        double[] radii = {3.0, 4.8, 7.5, 12.0};
        for (double r : radii) {
            for (int ai = 0; ai < 20; ai++) {
                double az = (ai + 0.23) * 18.0;
                for (int ei = 0; ei < 9; ei++) {
                    double el = -80.0 + ei * 20.0;
                    views.add(new View(orbit(r, az, el), target, 55.0));
                }
            }
        }
        double[][] extra = {
                {0.3, 2.6, -2.4}, {-0.3, 2.1, 2.4}, {2.4, 2.7, 0.2}, {-2.4, 1.9, -0.2},
                {1.6, 1.1, -1.7}, {-1.7, 3.9, 1.5}, {1.2, 5.5, 0.0}, {0.0, -0.5, 1.8},
                {1.9, 0.1, 1.9}, {-1.9, 4.8, -1.9}, {0.0, 5.8, 0.0}, {2.2, 0.4, 0.0}, {-2.2, 0.4, 0.0}
        };
        for (double[] p : extra) {
            views.add(new View(point(p), target, 68.0));
        }
        addInterior(views, new double[][]{
                {0, 2.25, 0}, {0, 2.25, 0.45}, {0, 2.25, -0.45}, {0.5, 2.25, 0}, {-0.5, 2.25, 0},
                {0, 1.4, 0}, {0, 3.5, 0}, {0, 4.3, 0}, {0, 0.6, 0}, {0.35, 2.6, 0.65},
                {-0.35, 1.9, -0.65}, {0.6, 2.0, 0.3}, {-0.6, 2.7, -0.3}
        });
        return views;
    }

    private static void scan(String name, List<View> views, int w, int h, boolean[] visible,
                             boolean[] removed) {
        long start = System.currentTimeMillis();
        int newlyVisible = 0;
        int restored = 0;
        for (View view : views) {
            boolean[] seen = render(view.eye, view.target, view.fov, w, h);
            for (Tri tri : tris) {
                if (tri.glass || !seen[tri.id]) {
                    continue;
                }
                if (!visible[tri.id]) {
                    visible[tri.id] = true;
                    newlyVisible++;
                }
                if (removed != null && removed[tri.id]) {
                    restored++;
                }
            }
        }
        System.out.println("  scan " + name + ": views=" + views.size() + " " + w + "x" + h
                + " time=" + ((System.currentTimeMillis() - start) / 1000) + "s"
                + " newlyVisible=" + newlyVisible
                + (removed != null ? " restored=" + restored : ""));
    }

    private static String format(double value) {
        if (Math.abs(value) < 5e-8) {
            value = 0.0;
        }
        String text = String.format(Locale.ROOT, "%.4f", value);
        while (text.contains(".") && (text.endsWith("0") || text.endsWith("."))) {
            text = text.substring(0, text.length() - 1);
        }
        return "-0".equals(text) ? "0" : text;
    }

    private static long key(double value) {
        return Math.round(value * 10000.0);
    }

    private static void writeObj(String path, Set<Integer> removedIds, String header)
            throws IOException {
        Map<String, Integer> index = new LinkedHashMap<>();
        List<String> vertices = new ArrayList<>();
        StringBuilder faces = new StringBuilder();
        int triangleCount = 0;
        for (String group : groupOrder) {
            StringBuilder groupFaces = new StringBuilder();
            for (Tri tri : tris) {
                if (!tri.group.equals(group) || removedIds.contains(tri.id)) {
                    continue;
                }
                int[] ids = new int[3];
                for (int k = 0; k < 3; k++) {
                    String signature = key(tri.p[k][0]) + "," + key(tri.p[k][1]) + ","
                            + key(tri.p[k][2]) + "," + key(tri.vt[k][0]) + "," + key(tri.vt[k][1])
                            + "," + key(tri.vn[k][0]) + "," + key(tri.vn[k][1]) + ","
                            + key(tri.vn[k][2]);
                    Integer id = index.get(signature);
                    if (id == null) {
                        id = index.size() + 1;
                        index.put(signature, id);
                        vertices.add("v " + format(tri.p[k][0]) + " " + format(tri.p[k][1]) + " "
                                + format(tri.p[k][2]));
                        vertices.add("vt " + format(tri.vt[k][0]) + " " + format(tri.vt[k][1]));
                        vertices.add("vn " + format(tri.vn[k][0]) + " " + format(tri.vn[k][1]) + " "
                                + format(tri.vn[k][2]));
                    }
                    ids[k] = id;
                }
                groupFaces.append("f ").append(ids[0]).append('/').append(ids[0]).append('/').append(ids[0])
                        .append(' ').append(ids[1]).append('/').append(ids[1]).append('/').append(ids[1])
                        .append(' ').append(ids[2]).append('/').append(ids[2]).append('/').append(ids[2])
                        .append('\n');
                triangleCount++;
            }
            if (groupFaces.length() > 0) {
                faces.append("g ").append(group).append('\n').append(groupFaces);
            }
        }
        StringBuilder out = new StringBuilder();
        out.append("# ").append(header).append('\n');
        out.append("# Optimized by source-art/armor-cage/ArmorCageOptimizer.java: hidden opaque triangles removed.\n");
        out.append("# 1 unit = 1 block; NORTH-authored (front = -Z); core cell centre at (0, 0, 0).\n");
        for (String line : vertices) {
            out.append(line).append('\n');
        }
        out.append(faces);
        Files.write(Paths.get(path), out.toString().getBytes(StandardCharsets.UTF_8));
        System.out.println("  wrote " + path + ": vertices=" + index.size() + " triangles=" + triangleCount);
    }

    private static final class VKey {
        final long x, y, z;

        VKey(long x, long y, long z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof VKey)) {
                return false;
            }
            VKey key = (VKey) other;
            return x == key.x && y == key.y && z == key.z;
        }

        @Override
        public int hashCode() {
            long h = x * 73856093L ^ y * 19349663L ^ z * 83492791L;
            return (int) (h ^ (h >>> 32));
        }
    }

    private static VKey vkey(double[] p) {
        return new VKey(key(p[0]), key(p[1]), key(p[2]));
    }

    private static long edgeKey(int a, int b) {
        int lo = Math.min(a, b);
        int hi = Math.max(a, b);
        return ((long) lo << 32) | (hi & 0xffffffffL);
    }

    private static double[] planeNormal(Tri tri) {
        return norm(cross(sub(tri.p[1], tri.p[0]), sub(tri.p[2], tri.p[0])));
    }

    private static String planeKey(Tri tri) {
        double[] n = planeNormal(tri);
        double d = dot(n, tri.p[0]);
        if (n[0] < -0.5 || (Math.abs(n[0]) <= 0.5 && n[1] < -0.5)
                || (Math.abs(n[0]) <= 0.5 && Math.abs(n[1]) <= 0.5 && n[2] < 0.0)) {
            n = new double[]{-n[0], -n[1], -n[2]};
            d = -d;
        }
        return key(n[0] * 100.0) + "," + key(n[1] * 100.0) + "," + key(n[2] * 100.0)
                + "|" + Math.round(d * 1000.0);
    }

    private static long cross2(long ax, long ay, long bx, long by, long cx, long cy) {
        return (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
    }

    private static boolean pointInTriangle(long px, long py, long ax, long ay, long bx, long by,
                                           long cx, long cy) {
        long d1 = cross2(ax, ay, bx, by, px, py);
        long d2 = cross2(bx, by, cx, cy, px, py);
        long d3 = cross2(cx, cy, ax, ay, px, py);
        boolean neg = d1 < 0 || d2 < 0 || d3 < 0;
        boolean pos = d1 > 0 || d2 > 0 || d3 > 0;
        return !(neg && pos);
    }

    /**
     * Merges connected flat coplanar regions into the smallest simple-polygon triangulation.
     * A component is only touched when every edge is shared by one or two triangles, the boundary
     * is one simple loop, every corner is flat-shaded along the plane, and each boundary vertex has
     * one UV/normal pair; this keeps the retriangulated surface pixel-equivalent to the original.
     */
    private static void planarSimplify(Set<Integer> removedIds, int[] planarStats) {
        Map<String, List<Tri>> buckets = new HashMap<>();
        for (Tri tri : new ArrayList<>(tris)) {
            if (removedIds.contains(tri.id) || tri.glass) {
                continue;
            }
            buckets.computeIfAbsent(tri.group + "|" + planeKey(tri), k -> new ArrayList<>()).add(tri);
        }

        for (List<Tri> bucket : buckets.values()) {
            if (bucket.size() < 3) {
                continue;
            }
            double[] pn = planeNormal(bucket.get(0));
            boolean flat = true;
            for (Tri tri : bucket) {
                double[] tn = planeNormal(tri);
                if (dot(tn, pn) < 0.999) {
                    flat = false;
                    break;
                }
                for (int k = 0; k < 3; k++) {
                    double[] vn = norm(tri.vn[k]);
                    if (dot(vn, pn) < 0.99) {
                        flat = false;
                        break;
                    }
                }
                if (!flat) {
                    break;
                }
            }
            if (!flat) {
                continue;
            }

            Map<VKey, Integer> vertexIds = new HashMap<>();
            List<VKey> vertices = new ArrayList<>();
            int n = bucket.size();
            int[][] triVerts = new int[n][3];
            for (int ti = 0; ti < n; ti++) {
                Tri tri = bucket.get(ti);
                for (int k = 0; k < 3; k++) {
                    VKey vk = vkey(tri.p[k]);
                    Integer id = vertexIds.get(vk);
                    if (id == null) {
                        id = vertices.size();
                        vertexIds.put(vk, id);
                        vertices.add(vk);
                    }
                    triVerts[ti][k] = id;
                }
            }

            Map<Long, List<Integer>> edgeTris = new HashMap<>();
            for (int ti = 0; ti < n; ti++) {
                for (int k = 0; k < 3; k++) {
                    long ek = edgeKey(triVerts[ti][k], triVerts[ti][(k + 1) % 3]);
                    edgeTris.computeIfAbsent(ek, key -> new ArrayList<>()).add(ti);
                }
            }

            int[] component = new int[n];
            Arrays.fill(component, -1);
            for (int start = 0; start < n; start++) {
                if (component[start] >= 0) {
                    continue;
                }
                List<Integer> members = new ArrayList<>();
                ArrayDeque<Integer> queue = new ArrayDeque<>();
                queue.add(start);
                component[start] = start;
                while (!queue.isEmpty()) {
                    int cur = queue.removeFirst();
                    members.add(cur);
                    for (int k = 0; k < 3; k++) {
                        long ek = edgeKey(triVerts[cur][k], triVerts[cur][(k + 1) % 3]);
                        for (int nb : edgeTris.get(ek)) {
                            if (component[nb] < 0) {
                                component[nb] = start;
                                queue.add(nb);
                            }
                        }
                    }
                }
                if (members.size() < 3) {
                    continue;
                }
                if (simplifyComponent(bucket, members, triVerts, vertices, removedIds, planarStats)) {
                    // Stats updated inside simplifyComponent.
                }
            }
        }
    }

    private static boolean simplifyComponent(List<Tri> bucket, List<Integer> members,
                                             int[][] triVerts, List<VKey> vertices,
                                             Set<Integer> removedIds, int[] planarStats) {
        Map<Long, Integer> edgeCount = new HashMap<>();
        for (int ti : members) {
            for (int k = 0; k < 3; k++) {
                long ek = edgeKey(triVerts[ti][k], triVerts[ti][(k + 1) % 3]);
                edgeCount.merge(ek, 1, Integer::sum);
            }
        }
        int boundaryEdges = 0;
        for (Integer count : edgeCount.values()) {
            if (count == 1) {
                boundaryEdges++;
            } else if (count != 2) {
                return false;
            }
        }
        if (boundaryEdges < 3) {
            return false;
        }

        Map<Integer, Integer> outMap = new HashMap<>();
        Map<Integer, Integer> inCount = new HashMap<>();
        for (int ti : members) {
            for (int k = 0; k < 3; k++) {
                int a = triVerts[ti][k];
                int b = triVerts[ti][(k + 1) % 3];
                if (edgeCount.get(edgeKey(a, b)) == 1) {
                    if (outMap.containsKey(a)) {
                        return false;
                    }
                    outMap.put(a, b);
                    inCount.merge(b, 1, Integer::sum);
                }
            }
        }
        if (outMap.size() != boundaryEdges || inCount.size() != boundaryEdges) {
            return false;
        }
        for (Integer count : inCount.values()) {
            if (count != 1) {
                return false;
            }
        }

        List<Integer> loop = new ArrayList<>();
        int startBoundary = outMap.keySet().iterator().next();
        int cur = startBoundary;
        do {
            loop.add(cur);
            Integer next = outMap.get(cur);
            if (next == null || loop.size() > boundaryEdges) {
                return false;
            }
            cur = next;
        } while (cur != startBoundary);
        if (loop.size() != boundaryEdges) {
            return false;
        }

        // Collapse exactly collinear boundary vertices.
        boolean changed = true;
        while (changed && loop.size() > 3) {
            changed = false;
            for (int i = 0; i < loop.size(); i++) {
                int ia = loop.get((i - 1 + loop.size()) % loop.size());
                int ib = loop.get(i);
                int ic = loop.get((i + 1) % loop.size());
                VKey a = vertices.get(ia), b = vertices.get(ib), c = vertices.get(ic);
                long abx = b.x - a.x, aby = b.y - a.y, abz = b.z - a.z;
                long bcx = c.x - b.x, bcy = c.y - b.y, bcz = c.z - b.z;
                long cx = aby * bcz - abz * bcy;
                long cy = abz * bcx - abx * bcz;
                long cz = abx * bcy - aby * bcx;
                if (cx == 0 && cy == 0 && cz == 0) {
                    long dot = abx * bcx + aby * bcy + abz * bcz;
                    if (dot <= 0) {
                        return false;
                    }
                    loop.remove(i);
                    changed = true;
                    break;
                }
            }
        }
        if (loop.size() < 3) {
            return false;
        }

        // One UV/normal pair per boundary vertex; interior attributes are not kept.
        Map<Integer, String> attrKeys = new HashMap<>();
        Map<Integer, double[]> vtByVertex = new HashMap<>();
        Map<Integer, double[]> vnByVertex = new HashMap<>();
        for (int ti : members) {
            Tri tri = bucket.get(ti);
            for (int k = 0; k < 3; k++) {
                int vid = triVerts[ti][k];
                String attr = key(tri.vt[k][0]) + "," + key(tri.vt[k][1]) + ","
                        + Math.round(tri.vn[k][0] * 1000.0) + "," + Math.round(tri.vn[k][1] * 1000.0)
                        + "," + Math.round(tri.vn[k][2] * 1000.0);
                String old = attrKeys.putIfAbsent(vid, attr);
                if (old != null && !old.equals(attr)) {
                    return false;
                }
                vtByVertex.putIfAbsent(vid, tri.vt[k]);
                vnByVertex.putIfAbsent(vid, tri.vn[k]);
            }
        }

        // 2D projection for ear clipping.
        double[] pn = planeNormal(bucket.get(members.get(0)));
        int axisA, axisB;
        double ax = Math.abs(pn[0]), ay = Math.abs(pn[1]), az = Math.abs(pn[2]);
        if (ax >= ay && ax >= az) {
            axisA = 1; axisB = 2;
        } else if (ay >= ax && ay >= az) {
            axisA = 0; axisB = 2;
        } else {
            axisA = 0; axisB = 1;
        }
        int ln = loop.size();
        long[] coordA = new long[ln];
        long[] coordB = new long[ln];
        for (int i = 0; i < ln; i++) {
            VKey v = vertices.get(loop.get(i));
            long[] c = {v.x, v.y, v.z};
            coordA[i] = c[axisA];
            coordB[i] = c[axisB];
        }
        long area2 = 0;
        for (int i = 0; i < ln; i++) {
            int j = (i + 1) % ln;
            area2 += coordA[i] * coordB[j] - coordA[j] * coordB[i];
        }
        if (area2 == 0) {
            return false;
        }
        List<Integer> polygon = new ArrayList<>();
        for (int i = 0; i < ln; i++) {
            polygon.add(i);
        }
        if (area2 < 0) {
            java.util.Collections.reverse(polygon);
        }
        List<int[]> ears = new ArrayList<>();
        while (polygon.size() > 3) {
            int m = polygon.size();
            boolean clipped = false;
            for (int i = 0; i < m; i++) {
                int ia = polygon.get((i - 1 + m) % m);
                int ib = polygon.get(i);
                int ic = polygon.get((i + 1) % m);
                if (cross2(coordA[ia], coordB[ia], coordA[ib], coordB[ib],
                        coordA[ic], coordB[ic]) <= 0) {
                    continue;
                }
                boolean contains = false;
                for (int j = 0; j < m; j++) {
                    int idx = polygon.get(j);
                    if (idx == ia || idx == ib || idx == ic) {
                        continue;
                    }
                    if (pointInTriangle(coordA[idx], coordB[idx], coordA[ia], coordB[ia],
                            coordA[ib], coordB[ib], coordA[ic], coordB[ic])) {
                        contains = true;
                        break;
                    }
                }
                if (contains) {
                    continue;
                }
                ears.add(new int[]{ia, ib, ic});
                polygon.remove(i);
                clipped = true;
                break;
            }
            if (!clipped) {
                return false;
            }
        }
        ears.add(new int[]{polygon.get(0), polygon.get(1), polygon.get(2)});
        if (ears.size() >= members.size()) {
            return false;
        }

        // Commit: remove old component triangles and append retriangulated ones.
        for (int ti : members) {
            removedIds.add(bucket.get(ti).id);
        }
        String group = bucket.get(members.get(0)).group;
        for (int[] ear : ears) {
            int[] ids = {loop.get(ear[0]), loop.get(ear[1]), loop.get(ear[2])};
            Tri tri = new Tri();
            tri.id = tris.size();
            tri.group = group;
            tri.glass = false;
            for (int k = 0; k < 3; k++) {
                VKey vk = vertices.get(ids[k]);
                tri.p[k] = new double[]{vk.x / 10000.0, vk.y / 10000.0, vk.z / 10000.0};
                tri.vt[k] = vtByVertex.get(ids[k]).clone();
                tri.vn[k] = vnByVertex.get(ids[k]).clone();
            }
            double[] n3 = norm(cross(sub(tri.p[1], tri.p[0]), sub(tri.p[2], tri.p[0])));
            if (dot(n3, pn) < 0.0) {
                double[] swapP = tri.p[1]; tri.p[1] = tri.p[2]; tri.p[2] = swapP;
                double[] swapT = tri.vt[1]; tri.vt[1] = tri.vt[2]; tri.vt[2] = swapT;
                double[] swapN = tri.vn[1]; tri.vn[1] = tri.vn[2]; tri.vn[2] = swapN;
            }
            tris.add(tri);
        }
        planarStats[0]++;
        planarStats[1] += members.size() - ears.size();
        planarStats[2] += members.size();
        planarStats[3] += ears.size();
        return true;
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 4) {
            throw new IllegalArgumentException(
                    "usage: ArmorCageOptimizer <in.obj> <out.obj> <cage|wall|ramp> <header>");
        }
        String input = args[0];
        String output = args[1];
        String profile = args[2];
        String header = args[3];
        load(input);

        if ("ramp".equals(profile)) {
            double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
            double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
            for (Tri tri : tris) {
                for (double[] p : tri.p) {
                    minX = Math.min(minX, p[0]); maxX = Math.max(maxX, p[0]);
                    minY = Math.min(minY, p[1]); maxY = Math.max(maxY, p[1]);
                    minZ = Math.min(minZ, p[2]); maxZ = Math.max(maxZ, p[2]);
                }
            }
            target = new double[]{(minX + maxX) * 0.5, (minY + maxY) * 0.5, (minZ + maxZ) * 0.5};
            double dx = (maxX - minX) * 0.5, dy = (maxY - minY) * 0.5, dz = (maxZ - minZ) * 0.5;
            viewScale = Math.max(0.25, Math.sqrt(dx * dx + dy * dy + dz * dz) / 3.18);
        } else {
            target = CAGE_TARGET;
            viewScale = 1.0;
        }

        int total = tris.size();
        System.out.println("ArmorCageOptimizer: " + input + " profile=" + profile + " tris=" + total
                + " target=" + format(target[0]) + "," + format(target[1]) + "," + format(target[2])
                + " viewScale=" + String.format(Locale.ROOT, "%.3f", viewScale));
        boolean[] visible = new boolean[total];
        scan("A", viewsA(), 512, 512, visible, null);
        scan("B", viewsB(), 512, 512, visible, null);
        boolean[] removed = new boolean[total];
        int candidateCount = 0;
        for (Tri tri : tris) {
            removed[tri.id] = !tri.glass && !visible[tri.id];
            if (removed[tri.id]) {
                candidateCount++;
            }
        }
        System.out.println("  hidden after A+B: " + candidateCount);
        scan("C", viewsC(), 768, 768, visible, removed);
        scan("D", viewsD(), 768, 768, visible, removed);

        Set<Integer> removedIds = new HashSet<>();
        int hiddenCount = 0;
        int glassCount = 0;
        Map<String, Integer> removedByGroup = new TreeMap<>();
        for (Tri tri : tris) {
            boolean remove = !tri.glass && !visible[tri.id];
            if (tri.glass) {
                glassCount++;
            }
            if (remove) {
                removedIds.add(tri.id);
                hiddenCount++;
                removedByGroup.merge(tri.group, 1, Integer::sum);
            }
        }
        System.out.println("  visibility: removed=" + hiddenCount + " opaque triangles of " + total
                + " (" + String.format(Locale.ROOT, "%.1f", hiddenCount * 100.0 / total)
                + "%), keptGlass=" + glassCount + ", remaining=" + (total - hiddenCount));
        System.out.println("  removed by group=" + removedByGroup);

        int[] planarStats = new int[4];
        planarSimplify(removedIds, planarStats);
        int finalCount = tris.size() - removedIds.size();
        System.out.println("  planar: components=" + planarStats[0] + " oldTriangles=" + planarStats[2]
                + " newTriangles=" + planarStats[3] + " saved=" + planarStats[1]);
        System.out.println("  final: triangles=" + finalCount + " of " + total + " (-"
                + (total - finalCount) + ", "
                + String.format(Locale.ROOT, "%.1f", (total - finalCount) * 100.0 / total) + "%)");
        writeObj(output, removedIds, header);
    }
}
