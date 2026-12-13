package dev.vornmc.groundrules.config

import dev.vornmc.groundrules.util.Glob

class StructureSelector private constructor(
    @get:JvmName("type") val type: Type,
    @get:JvmName("pattern") val pattern: String
) {
    enum class Type {
        TAG,
        MOTIF,
        EXACT
    }

    fun matches(structureId: String, tags: Set<String>): Boolean = when (type) {
        Type.TAG -> pattern in tags
        Type.MOTIF -> Glob.matches(pattern, structureId)
        Type.EXACT -> pattern == structureId
    }

    private fun literalChars(): Int =
        if (type == Type.MOTIF) Glob.literalChars(pattern) else pattern.length

    private fun wildcardCount(): Int =
        if (type == Type.MOTIF) Glob.wildcardCount(pattern) else 0

    override fun toString(): String = pattern

    companion object {
        @JvmField
        val SPECIFICITY: Comparator<StructureSelector> = Comparator { a, b ->
            var c = a.literalChars().compareTo(b.literalChars())
            if (c != 0) return@Comparator c
            c = b.wildcardCount().compareTo(a.wildcardCount())
            if (c != 0) return@Comparator c
            a.pattern.length.compareTo(b.pattern.length)
        }

        @JvmStatic
        fun parse(raw: String): StructureSelector {
            val value = raw.trim()
            if (value.startsWith("#")) return StructureSelector(Type.TAG, value)
            if (value.indexOf('*') >= 0 || value.indexOf('?') >= 0) {
                return StructureSelector(Type.MOTIF, value)
            }
            return StructureSelector(Type.EXACT, value)
        }
    }
}
