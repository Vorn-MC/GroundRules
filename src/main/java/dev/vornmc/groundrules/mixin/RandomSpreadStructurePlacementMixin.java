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
    @Inject(method = "getPotentialStructureChunk", at = @At("RETURN"), cancellable = true, remap = false)
    private void groundrules$relocate(
            long seed,
            int chunkX,
            int chunkZ,
            CallbackInfoReturnable<ChunkPos> cir
    ) {
        ChunkPos original = cir.getReturnValue();
        if (original == null) {
            return;
        }
        ChunkPos relocated = GroundRules.relocate(
                (RandomSpreadStructurePlacement) (Object) this,
                seed,
                chunkX,
                chunkZ,
                original
        );
        if (relocated != null && !relocated.equals(original)) {
            cir.setReturnValue(relocated);
        }
    }
}
