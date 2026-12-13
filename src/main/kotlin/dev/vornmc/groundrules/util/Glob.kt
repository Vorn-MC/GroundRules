package dev.vornmc.groundrules.util

object Glob {
    @JvmStatic
    fun matches(pattern: String, value: String): Boolean {
        var p = 0
        var v = 0
        var star = -1
        var mark = 0
        while (v < value.length) {
            if (p < pattern.length && (pattern[p] == '?' || pattern[p] == value[v])) {
                p++
                v++
            } else if (p < pattern.length && pattern[p] == '*') {
                star = p++
                mark = v
            } else if (star >= 0) {
                p = star + 1
                v = ++mark
            } else {
                return false
            }
        }
        while (p < pattern.length && pattern[p] == '*') {
            p++
        }
        return p == pattern.length
    }

    @JvmStatic
    fun literalChars(pattern: String): Int = pattern.count { it != '*' && it != '?' }

    @JvmStatic
    fun wildcardCount(pattern: String): Int = pattern.count { it == '*' || it == '?' }
}
