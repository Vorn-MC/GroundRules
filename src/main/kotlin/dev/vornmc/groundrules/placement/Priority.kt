package dev.vornmc.groundrules.placement

object Priority {
    @JvmStatic
    fun yields(priorityA: Int, idA: String, priorityB: Int, idB: String): Boolean =
        priorityA > priorityB || (priorityA == priorityB && idA.compareTo(idB) > 0)
}
