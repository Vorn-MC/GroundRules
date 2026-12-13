package dev.vornmc.groundrules.placement

import dev.vornmc.groundrules.compat.SaltAccess
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.levelgen.LegacyRandomSource
import net.minecraft.world.level.levelgen.WorldgenRandom
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement

object VanillaPlacement {
    @JvmStatic
    fun original(
        placement: RandomSpreadStructurePlacement,
        seed: Long,
        chunkX: Int,
        chunkZ: Int
    ): ChunkPos {
        val spacing = placement.spacing()
        val separation = placement.separation()
        val cellX = Math.floorDiv(chunkX, spacing)
        val cellZ = Math.floorDiv(chunkZ, spacing)
        val random = WorldgenRandom(LegacyRandomSource(0L))
        val salt = (placement as SaltAccess).`groundrules$salt`()
        random.setLargeFeatureWithSalt(seed, cellX, cellZ, salt)
        val range = spacing - separation
        val offsetX = placement.spreadType().evaluate(random, range)
        val offsetZ = placement.spreadType().evaluate(random, range)
        return ChunkPos(cellX * spacing + offsetX, cellZ * spacing + offsetZ)
    }
}
