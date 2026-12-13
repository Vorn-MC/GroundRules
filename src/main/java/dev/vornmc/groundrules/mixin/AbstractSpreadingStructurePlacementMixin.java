package dev.vornmc.groundrules.mixin;

import dev.vornmc.groundrules.GroundRules;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.AbstractSpreadingStructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AbstractSpreadingStructurePlacement.class, remap = false)
public abstract class AbstractSpreadingStructurePlacementMixin {
    @Inject(method = "isStructureChunk", at = @At("RETURN"), remap = false)
    private void groundrules$logStructureChunk(ChunkGeneratorStructureState state, int chunkX, int chunkZ, CallbackInfoReturnable<Boolean> cir) {
        GroundRules.logOnce(
                "isStructureChunk",
                "Ground Rules hook: isStructureChunk called (result={})",
                cir.getReturnValueZ()
        );
    }
}
