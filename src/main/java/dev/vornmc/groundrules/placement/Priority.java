package dev.vornmc.groundrules.placement;

public final class Priority {
    private Priority() {
    }

    public static boolean yields(int priorityA, String idA, int priorityB, String idB) {
        return priorityA > priorityB || (priorityA == priorityB && idA.compareTo(idB) > 0);
    }
}
