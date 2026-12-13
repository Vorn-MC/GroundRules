package dev.vornmc.groundrules.mixin;

import net.minecraft.world.level.levelgen.structure.placement.AbstractSpreadingStructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = AbstractSpreadingStructurePlacement.class, remap = false)
public interface AbstractSpreadingStructurePlacementAccessor {
    @Accessor("salt")
    int groundrules$salt();
}
