// SPDX-License-Identifier: GPL-3.0-only
package com.ntmdoors.door;

import java.util.ArrayList;
import java.util.List;

/**
 * Optional block-grid light-occlusion description for a door whose moving panels should block
 * vanilla skylight and block light.
 *
 * <p>Light cells are whole blocks: cell {@code (x, y)} covers model-space
 * {@code x - 0.5 .. x + 0.5} and {@code y .. y + 1} relative to the core cell. Fixed rectangles
 * are always opaque (frame, stationary leaves). Moving rectangles describe a closed-pose horizontal
 * interval that slides by {@link #movingRect} during a fraction of the door's opening and covers
 * the given rows. A dynamic cell is light-blocking while the union of moving intervals covers more
 * than half of its width, which makes a cell clear/open when it is at least half uncovered.</p>
 */
public final class DoorLightMap {

    private static final double EPS = 1.0E-4D;

    public final int minX, maxX, minY, maxY;

    private final boolean[] fixed;
    private final List<Mover> movers = new ArrayList<>();

    private static final class Mover {
        final double x0, x1, dx;
        final float start, end;
        final int yMin, yMax;

        Mover(double x0, double x1, double dx, float start, float end, int yMin, int yMax) {
            this.x0 = x0;
            this.x1 = x1;
            this.dx = dx;
            this.start = start;
            this.end = end;
            this.yMin = yMin;
            this.yMax = yMax;
        }

        double shift(float open) {
            float span = end - start;
            float p;
            if (span <= 0F) {
                p = open >= end ? 1F : 0F;
            } else {
                p = (open - start) / span;
                p = p < 0F ? 0F : (p > 1F ? 1F : p);
                p = p * p * (3F - 2F * p);
            }
            return dx * p;
        }
    }

    public DoorLightMap(int minX, int maxX, int minY, int maxY) {
        if (minX > maxX || minY > maxY) {
            throw new IllegalArgumentException("Invalid light cell bounds");
        }
        this.minX = minX;
        this.maxX = maxX;
        this.minY = minY;
        this.maxY = maxY;
        this.fixed = new boolean[cellCount()];
    }

    public int width() {
        return maxX - minX + 1;
    }

    public int height() {
        return maxY - minY + 1;
    }

    public int cellCount() {
        return width() * height();
    }

    public boolean contains(int x, int y) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY;
    }

    public int index(int x, int y) {
        return (x - minX) * height() + (y - minY);
    }

    /** Marks an inclusive rectangle of cells as always light-blocking. */
    public DoorLightMap fixedRect(int x0, int x1, int y0, int y1) {
        if (x0 > x1 || y0 > y1 || x0 < minX || x1 > maxX || y0 < minY || y1 > maxY) {
            throw new IllegalArgumentException("Fixed light rectangle outside the light grid");
        }
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) fixed[index(x, y)] = true;
        }
        return this;
    }

    /**
     * Adds a sliding horizontal blocker. {@code x0..x1} is its closed-pose model-space X interval,
     * {@code dx} its full translation over open fraction {@code start..end}, and {@code y0..y1} the
     * inclusive cell rows it covers. The interval is treated as half-open for edge contact.
     */
    public DoorLightMap movingRect(double x0, double x1, double dx, float start, float end,
                                   int y0, int y1) {
        if (x0 >= x1 || y0 > y1 || y0 < minY || y1 > maxY) {
            throw new IllegalArgumentException("Invalid moving light rectangle");
        }
        if (start < 0F || end > 1F || start >= end) {
            throw new IllegalArgumentException("Invalid moving light interval");
        }
        movers.add(new Mover(x0, x1, dx, start, end, y0, y1));
        return this;
    }

    public boolean isFixed(int x, int y) {
        return contains(x, y) && fixed[index(x, y)];
    }

    public boolean hasMovers() {
        return !movers.isEmpty();
    }

    /**
     * True when the cell is light-blocking at {@code open}. Cells outside the grid are never
     * blocking. When {@code includeMovers} is false only the fixed frame/outer cells remain.
     */
    public boolean isBlocked(int x, int y, float open, boolean includeMovers) {
        if (!contains(x, y)) return false;
        if (fixed[index(x, y)]) return true;
        if (!includeMovers || movers.isEmpty()) return false;

        float t = Math.max(0F, Math.min(1F, open));
        double cellMin = x - 0.5D;
        double cellMax = x + 0.5D;

        // Clip each translated interval to the cell column and measure the covered union.
        double[] starts = new double[movers.size()];
        double[] ends = new double[movers.size()];
        int n = 0;
        for (Mover mover : movers) {
            if (y < mover.yMin || y > mover.yMax) continue;
            double shift = mover.shift(t);
            double a = mover.x0 + shift;
            double b = mover.x1 + shift;
            if (b <= cellMin + EPS || a >= cellMax - EPS) continue;
            starts[n] = Math.max(cellMin, a);
            ends[n] = Math.min(cellMax, b);
            n++;
        }
        if (n == 0) return false;
        // Insertion sort: at most a handful of leaves per cell.
        for (int i = 1; i < n; i++) {
            double sa = starts[i], sb = ends[i];
            int j = i - 1;
            while (j >= 0 && starts[j] > sa) {
                starts[j + 1] = starts[j];
                ends[j + 1] = ends[j];
                j--;
            }
            starts[j + 1] = sa;
            ends[j + 1] = sb;
        }
        double covered = 0D;
        double runStart = starts[0], runEnd = ends[0];
        for (int i = 1; i < n; i++) {
            if (starts[i] <= runEnd + EPS) {
                if (ends[i] > runEnd) runEnd = ends[i];
            } else {
                covered += runEnd - runStart;
                runStart = starts[i];
                runEnd = ends[i];
            }
        }
        covered += runEnd - runStart;
        return covered > 0.5D + EPS;
    }
}
