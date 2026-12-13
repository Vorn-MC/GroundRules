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
    @Inject(method = "findValidGenerationPoint", at = @At("HEAD"), cancellable = true, remap = false)
    private void groundrules$checkFlatness(
            Structure.GenerationContext context,
            CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir
    ) {
        if (!GroundRules.allowGenerationPoint((Structure) (Object) this, context)) {
            cir.setReturnValue(Optional.empty());
        }
    }
}
