package dev.vornmc.groundrules.placement

import dev.vornmc.groundrules.config.FlatnessRule

@JvmRecord
data class HeightMetrics(
    val min: Int,
    val max: Int,
    val relief: Int,
    val maxSlope: Double,
    val water: Boolean,
    val lava: Boolean
) {
    fun passes(rule: FlatnessRule): Boolean =
        relief <= rule.maxRelief &&
            maxSlope <= rule.maxSlope &&
            (rule.allowWater || !water) &&
            (rule.allowLava || !lava)

    enum class FluidKind(
        @get:JvmName("water") val water: Boolean,
        @get:JvmName("lava") val lava: Boolean
    ) {
        NONE(false, false),
        WATER(true, false),
        LAVA(false, true),
        BOTH(true, true)
    }

    companion object {
        @JvmStatic
        fun sample(
            context: PlacementContext,
            centerX: Int,
            centerZ: Int,
            rule: FlatnessRule,
            step: Int
        ): HeightMetrics {
            val sampleStep = maxOf(1, step)
            var radius = maxOf(sampleStep, rule.footprintRadius)
            // Keep the grid at 5x5 or smaller: every height sample builds a full noise column.
            val effectiveStep = maxOf(sampleStep, maxOf(1, (radius + 1) / 2))
            var count = (radius * 2) / effectiveStep + 1
            if (count < 3) {
                radius = effectiveStep
                count = 3
            }
            val startX = centerX - radius
            val startZ = centerZ - radius

            val lastOffset = (count - 1) * effectiveStep - radius
            val centerHeight = context.heightAt(centerX, centerZ, rule.heightmap)
            val eastHeight = context.heightAt(centerX + lastOffset, centerZ, rule.heightmap)
            val southHeight = context.heightAt(centerX, centerZ + lastOffset, rule.heightmap)
            val coarseMin = minOf(centerHeight, minOf(eastHeight, southHeight))
            val coarseMax = maxOf(centerHeight, maxOf(eastHeight, southHeight))

            val checkWater = !rule.allowWater
            val checkLava = !rule.allowLava
            var water = false
            var lava = false
            if (checkWater || checkLava) {
                val fluid = context.fluidAt(centerX, centerZ, centerHeight, rule.heightmap)
                water = fluid.water
                lava = fluid.lava
                if ((water && checkWater) || (lava && checkLava)) {
                    return HeightMetrics(coarseMin, coarseMax, coarseMax - coarseMin, 0.0, water, lava)
                }
            }

            if (coarseMax - coarseMin > rule.maxRelief) {
                return HeightMetrics(coarseMin, coarseMax, coarseMax - coarseMin, 0.0, water, lava)
            }

            val heights = Array(count) { IntArray(count) }
            for (ix in 0 until count) {
                val x = startX + ix * effectiveStep
                for (iz in 0 until count) {
                    val z = startZ + iz * effectiveStep
                    heights[ix][iz] = context.heightAt(x, z, rule.heightmap)
                }
            }

            if (checkWater) {
                val last = count - 1
                val probes = arrayOf(
                    intArrayOf(count / 2, count / 2),
                    intArrayOf(0, 0),
                    intArrayOf(0, last),
                    intArrayOf(last, 0),
                    intArrayOf(last, last)
                )
                for (probe in probes) {
                    val ix = probe[0]
                    val iz = probe[1]
                    val x = startX + ix * effectiveStep
                    val z = startZ + iz * effectiveStep
                    val fluid = context.fluidAt(x, z, heights[ix][iz], rule.heightmap)
                    water = water || fluid.water
                    lava = lava || fluid.lava
                }
            }
            return fromGrid(heights, effectiveStep, water, lava)
        }

        @JvmStatic
        fun sampleThree(
            context: PlacementContext,
            centerX: Int,
            centerZ: Int,
            rule: FlatnessRule,
            step: Int
        ): HeightMetrics {
            val distance = maxOf(1, step)
            val center = context.heightAt(centerX, centerZ, rule.heightmap)
            val east = context.heightAt(centerX + distance, centerZ, rule.heightmap)
            val south = context.heightAt(centerX, centerZ + distance, rule.heightmap)
            val min = minOf(center, minOf(east, south))
            val max = maxOf(center, maxOf(east, south))
            val maxSlope = maxOf(kotlin.math.abs(center - east), kotlin.math.abs(center - south)) / distance.toDouble()
            return HeightMetrics(min, max, max - min, maxSlope, false, false)
        }

        @JvmStatic
        fun fromGrid(heights: Array<IntArray>, step: Int, water: Boolean, lava: Boolean): HeightMetrics {
            var min = Int.MAX_VALUE
            var max = Int.MIN_VALUE
            for (row in heights) {
                for (height in row) {
                    min = minOf(min, height)
                    max = maxOf(max, height)
                }
            }

            var maxSlope = 0.0
            for (x in heights.indices) {
                for (z in heights[x].indices) {
                    val height = heights[x][z]
                    if (x + 1 < heights.size) {
                        maxSlope = maxOf(
                            maxSlope,
                            kotlin.math.abs(height - heights[x + 1][z]) / step.toDouble()
                        )
                    }
                    if (z + 1 < heights[x].size) {
                        maxSlope = maxOf(
                            maxSlope,
                            kotlin.math.abs(height - heights[x][z + 1]) / step.toDouble()
                        )
                    }
                }
            }

            return HeightMetrics(min, max, max - min, maxSlope, water, lava)
        }
    }
}
