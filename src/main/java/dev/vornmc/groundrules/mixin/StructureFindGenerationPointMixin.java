package dev.vornmc.groundrules.mixin;

import dev.vornmc.groundrules.GroundRules;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(value = Structure.class, remap = false)
public abstract class StructureFindGenerationPointMixin {
    @Inject(method = "findValidGenerationPoint", at = @At("RETURN"), remap = false)
    private void groundrules$logFindValidGenerationPoint(
            Structure.GenerationContext context,
            CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir
    ) {
        Optional<Structure.GenerationStub> result = cir.getReturnValue();
        GroundRules.logOnce(
                "findValidGenerationPoint",
                "Ground Rules hook: findValidGenerationPoint called for {} (present={})",
                getClass().getSimpleName(),
                result != null && result.isPresent()
        );
    }
}
