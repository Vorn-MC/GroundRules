package dev.vornmc.groundrules.mixin;

import dev.vornmc.groundrules.GroundRules;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;

@Mixin(value = ChunkGenerator.class, remap = false)
public abstract class ChunkGeneratorMixin {
    @Inject(method = "createStructures", at = @At("HEAD"), remap = false)
    private void groundrules$registerContext(
            HolderGetter.Provider registryAccess,
            ChunkGeneratorStructureState state,
            StructureManager structureManager,
            ChunkAccess chunk,
            StructureTemplateManager templateManager,
            ResourceKey<Level> dimension,
            CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir
    ) {
        GroundRules.registerContext(
                state,
                (ChunkGenerator) (Object) this,
                chunk.getHeightAccessorForGeneration(),
                dimension.identifier().toString()
        );
    }
}
