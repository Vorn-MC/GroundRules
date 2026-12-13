package dev.vornmc.groundrules.mixin;

import dev.vornmc.groundrules.GroundRules;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = RandomSpreadStructurePlacement.class, remap = false)
public abstract class RandomSpreadStructurePlacementMixin {
    @Inject(method = "getPotentialStructureChunk", at = @At("RETURN"), remap = false)
    private void groundrules$logPotentialChunk(long seed, int chunkX, int chunkZ, CallbackInfoReturnable<ChunkPos> cir) {
        GroundRules.logOnce(
                "getPotentialStructureChunk",
                "Ground Rules hook: getPotentialStructureChunk called (hasResult={})",
                cir.getReturnValue() != null
        );
    }
}
