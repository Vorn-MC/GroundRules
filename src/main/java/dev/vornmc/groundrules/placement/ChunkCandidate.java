package dev.vornmc.groundrules.placement;

public record ChunkCandidate(int x, int z) {
    public int distanceSquared(int otherX, int otherZ) {
        int dx = x - otherX;
        int dz = z - otherZ;
        return dx * dx + dz * dz;
    }
}
