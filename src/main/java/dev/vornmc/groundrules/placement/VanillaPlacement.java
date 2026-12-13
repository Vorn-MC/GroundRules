package dev.vornmc.groundrules.placement;

import dev.vornmc.groundrules.mixin.AbstractSpreadingStructurePlacementAccessor;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

public final class VanillaPlacement {
    private VanillaPlacement() {
    }

    public static ChunkPos original(RandomSpreadStructurePlacement placement, long seed, int chunkX, int chunkZ) {
        int spacing = placement.spacing();
        int separation = placement.separation();
        int cellX = Math.floorDiv(chunkX, spacing);
        int cellZ = Math.floorDiv(chunkZ, spacing);
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
        int salt = ((AbstractSpreadingStructurePlacementAccessor) (Object) placement).groundrules$salt();
        random.setLargeFeatureWithSalt(seed, cellX, cellZ, salt);
        int range = spacing - separation;
        int offsetX = placement.spreadType().evaluate(random, range);
        int offsetZ = placement.spreadType().evaluate(random, range);
        return new ChunkPos(cellX * spacing + offsetX, cellZ * spacing + offsetZ);
    }
}
