package dev.vornmc.groundrules.mixin;

import dev.vornmc.groundrules.GroundRules;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Structure.class, remap = false)
public abstract class StructureTerrainAdaptationMixin {
    @Inject(method = "terrainAdaptation", at = @At("RETURN"), remap = false)
    private void groundrules$logTerrainAdaptation(CallbackInfoReturnable<TerrainAdjustment> cir) {
        GroundRules.logOnce(
                "terrainAdaptation",
                "Ground Rules hook: terrainAdaptation called for {} -> {}",
                getClass().getSimpleName(),
                cir.getReturnValue()
        );
    }
}
