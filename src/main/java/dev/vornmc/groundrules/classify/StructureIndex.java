package dev.vornmc.groundrules.classify;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class StructureIndex {
    private final Map<String, StructureInfo> byId;
    private final Map<Structure, StructureInfo> byStructure;
    private final List<StructureInfo> all;

    private StructureIndex(Map<String, StructureInfo> byId, Map<Structure, StructureInfo> byStructure, List<StructureInfo> all) {
        this.byId = byId;
        this.byStructure = byStructure;
        this.all = all;
    }

    public static StructureIndex empty() {
        return new StructureIndex(Map.of(), Collections.emptyMap(), List.of());
    }

    public static StructureIndex build(MinecraftServer server) {
        Registry<Structure> registry = server.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        Map<String, StructureInfo> byId = new LinkedHashMap<>();
        Map<Structure, StructureInfo> byStructure = new IdentityHashMap<>();
        List<StructureInfo> all = new ArrayList<>();

        for (Holder.Reference<Structure> holder : registry.listElements().toList()) {
            Identifier id = holder.key().identifier();
            Set<String> tags = new HashSet<>();
            holder.tags().forEach(tag -> tags.add("#" + tag.location()));
            Structure structure = holder.value();
            StructureClassifier.addHeuristicTags(tags, structure);
            StructureInfo info = new StructureInfo(
                    id,
                    Set.copyOf(tags),
                    structure.terrainAdaptation(),
                    structure.step(),
                    structure,
                    holder
            );
            byId.put(info.idString(), info);
            byStructure.put(structure, info);
            all.add(info);
        }

        return new StructureIndex(
                Map.copyOf(byId),
                Collections.unmodifiableMap(byStructure),
                List.copyOf(all)
        );
    }

    public StructureInfo byStructure(Structure structure) {
        return byStructure.get(structure);
    }

    public StructureInfo byId(String id) {
        return byId.get(id);
    }

    public List<StructureInfo> all() {
        return all;
    }

    public int size() {
        return all.size();
    }
}
