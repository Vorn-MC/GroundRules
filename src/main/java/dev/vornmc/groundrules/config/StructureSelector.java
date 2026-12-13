package dev.vornmc.groundrules.config;

import dev.vornmc.groundrules.util.Glob;

import java.util.Comparator;
import java.util.Set;

public final class StructureSelector {
    public enum Type {
        TAG,
        MOTIF,
        EXACT
    }

    public static final Comparator<StructureSelector> SPECIFICITY = (a, b) -> {
        int c = Integer.compare(a.literalChars(), b.literalChars());
        if (c != 0) {
            return c;
        }
        c = Integer.compare(b.wildcardCount(), a.wildcardCount());
        if (c != 0) {
            return c;
        }
        return Integer.compare(a.pattern.length(), b.pattern.length());
    };

    private final Type type;
    private final String pattern;

    private StructureSelector(Type type, String pattern) {
        this.type = type;
        this.pattern = pattern;
    }

    public static StructureSelector parse(String raw) {
        String value = raw.trim();
        if (value.startsWith("#")) {
            return new StructureSelector(Type.TAG, value);
        }
        if (value.indexOf('*') >= 0 || value.indexOf('?') >= 0) {
            return new StructureSelector(Type.MOTIF, value);
        }
        return new StructureSelector(Type.EXACT, value);
    }

    public boolean matches(String structureId, Set<String> tags) {
        return switch (type) {
            case TAG -> tags.contains(pattern);
            case MOTIF -> Glob.matches(pattern, structureId);
            case EXACT -> pattern.equals(structureId);
        };
    }

    public Type type() {
        return type;
    }

    public String pattern() {
        return pattern;
    }

    private int literalChars() {
        return type == Type.MOTIF ? Glob.literalChars(pattern) : pattern.length();
    }

    private int wildcardCount() {
        return type == Type.MOTIF ? Glob.wildcardCount(pattern) : 0;
    }

    @Override
    public String toString() {
        return pattern;
    }
}
