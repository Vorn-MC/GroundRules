package dev.vornmc.groundrules.placement;

import dev.vornmc.groundrules.config.FlatnessRule;

public record HeightMetrics(int min, int max, int relief, double maxSlope, boolean water, boolean lava) {
    public static HeightMetrics sample(PlacementContext context, int centerX, int centerZ, FlatnessRule rule, int step) {
        int sampleStep = Math.max(1, step);
        int radius = Math.max(sampleStep, rule.footprintRadius());
        int count = (radius * 2) / sampleStep + 1;
        if (count < 3) {
            radius = sampleStep;
            count = 3;
        }
        int startX = centerX - radius;
        int startZ = centerZ - radius;

        int[][] heights = new int[count][count];
        boolean water = false;
        boolean lava = false;
        for (int ix = 0; ix < count; ix++) {
            int x = startX + ix * sampleStep;
            for (int iz = 0; iz < count; iz++) {
                int z = startZ + iz * sampleStep;
                int height = context.heightAt(x, z, rule.heightmap());
                heights[ix][iz] = height;
                FluidKind fluid = context.fluidAt(x, z, height, rule.heightmap());
                water |= fluid.water();
                lava |= fluid.lava();
            }
        }
        return fromGrid(heights, sampleStep, water, lava);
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
