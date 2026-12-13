package dev.vornmc.groundrules.placement;

import dev.vornmc.groundrules.config.FlatnessRule;

public record HeightMetrics(int min, int max, int relief, double maxSlope, boolean water, boolean lava) {
    public static HeightMetrics sample(PlacementContext context, int centerX, int centerZ, FlatnessRule rule, int step) {
        int sampleStep = Math.max(1, step);
        int radius = Math.max(sampleStep, rule.footprintRadius());
        // Keep the grid at 5x5 or smaller: every height sample builds a full noise column.
        int effectiveStep = Math.max(sampleStep, Math.max(1, (radius + 1) / 2));
        int count = (radius * 2) / effectiveStep + 1;
        if (count < 3) {
            radius = effectiveStep;
            count = 3;
        }
        int startX = centerX - radius;
        int startZ = centerZ - radius;

        int lastOffset = (count - 1) * effectiveStep - radius;
        int centerHeight = context.heightAt(centerX, centerZ, rule.heightmap());
        int eastHeight = context.heightAt(centerX + lastOffset, centerZ, rule.heightmap());
        int southHeight = context.heightAt(centerX, centerZ + lastOffset, rule.heightmap());
        int coarseMin = Math.min(centerHeight, Math.min(eastHeight, southHeight));
        int coarseMax = Math.max(centerHeight, Math.max(eastHeight, southHeight));

        boolean checkWater = !rule.allowWater();
        boolean checkLava = !rule.allowLava();
        boolean water = false;
        boolean lava = false;
        if (checkWater || checkLava) {
            FluidKind fluid = context.fluidAt(centerX, centerZ, centerHeight, rule.heightmap());
            water = fluid.water();
            lava = fluid.lava();
            if ((water && checkWater) || (lava && checkLava)) {
                return new HeightMetrics(coarseMin, coarseMax, coarseMax - coarseMin, 0.0, water, lava);
            }
        }

        if (coarseMax - coarseMin > rule.maxRelief()) {
            return new HeightMetrics(coarseMin, coarseMax, coarseMax - coarseMin, 0.0, water, lava);
        }

        int[][] heights = new int[count][count];
        for (int ix = 0; ix < count; ix++) {
            int x = startX + ix * effectiveStep;
            for (int iz = 0; iz < count; iz++) {
                int z = startZ + iz * effectiveStep;
                heights[ix][iz] = context.heightAt(x, z, rule.heightmap());
            }
        }

        if (checkWater) {
            int last = count - 1;
            int[][] probes = {{count / 2, count / 2}, {0, 0}, {0, last}, {last, 0}, {last, last}};
            for (int[] probe : probes) {
                int ix = probe[0];
                int iz = probe[1];
                int x = startX + ix * effectiveStep;
                int z = startZ + iz * effectiveStep;
                FluidKind fluid = context.fluidAt(x, z, heights[ix][iz], rule.heightmap());
                water |= fluid.water();
                lava |= fluid.lava();
            }
        }
        return fromGrid(heights, effectiveStep, water, lava);
    }

    public static HeightMetrics sampleThree(PlacementContext context, int centerX, int centerZ, FlatnessRule rule, int step) {
        int distance = Math.max(1, step);
        int center = context.heightAt(centerX, centerZ, rule.heightmap());
        int east = context.heightAt(centerX + distance, centerZ, rule.heightmap());
        int south = context.heightAt(centerX, centerZ + distance, rule.heightmap());
        int min = Math.min(center, Math.min(east, south));
        int max = Math.max(center, Math.max(east, south));
        double maxSlope = Math.max(Math.abs(center - east), Math.abs(center - south)) / (double) distance;
        return new HeightMetrics(min, max, max - min, maxSlope, false, false);
    }

    public static HeightMetrics fromGrid(int[][] heights, int step, boolean water, boolean lava) {
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (int[] row : heights) {
            for (int height : row) {
                min = Math.min(min, height);
                max = Math.max(max, height);
            }
        }

        double maxSlope = 0.0;
        for (int x = 0; x < heights.length; x++) {
            for (int z = 0; z < heights[x].length; z++) {
                int height = heights[x][z];
                if (x + 1 < heights.length) {
                    maxSlope = Math.max(maxSlope, Math.abs(height - heights[x + 1][z]) / (double) step);
                }
                if (z + 1 < heights[x].length) {
                    maxSlope = Math.max(maxSlope, Math.abs(height - heights[x][z + 1]) / (double) step);
                }
            }
        }

        return new HeightMetrics(min, max, max - min, maxSlope, water, lava);
    }

    public boolean passes(FlatnessRule rule) {
        return relief <= rule.maxRelief()
                && maxSlope <= rule.maxSlope()
                && (rule.allowWater() || !water)
                && (rule.allowLava() || !lava);
    }

    public enum FluidKind {
        NONE(false, false),
        WATER(true, false),
        LAVA(false, true),
        BOTH(true, true);

        private final boolean water;
        private final boolean lava;

        FluidKind(boolean water, boolean lava) {
            this.water = water;
            this.lava = lava;
        }

        public boolean water() {
            return water;
        }

        public boolean lava() {
            return lava;
        }
    }
}
