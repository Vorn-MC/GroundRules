package dev.vornmc.groundrules.placement

@JvmRecord
data class ChunkCandidate(val x: Int, val z: Int) {
    fun distanceSquared(otherX: Int, otherZ: Int): Int {
        val dx = x - otherX
        val dz = z - otherZ
        return dx * dx + dz * dz
    }
}
