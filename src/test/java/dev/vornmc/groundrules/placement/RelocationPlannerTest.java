package dev.vornmc.groundrules.placement;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RelocationPlannerTest {
    @Test
    void ordersCandidatesDeterministically() {
        List<ChunkCandidate> candidates = RelocationPlanner.candidates(0, 0, 34, 8, 4, 32);
        assertEquals(new ChunkCandidate(0, 0), candidates.get(0));
        assertEquals(new ChunkCandidate(0, 1), candidates.get(1));
        assertEquals(new ChunkCandidate(1, 0), candidates.get(2));
        assertEquals(candidates, RelocationPlanner.candidates(0, 0, 34, 8, 4, 32));
    }

    @Test
    void staysInsideTheCellAndHonoursLimits() {
        List<ChunkCandidate> candidates = RelocationPlanner.candidates(10, 10, 34, 8, 4, 32);
        assertEquals(32, candidates.size());
        for (ChunkCandidate candidate : candidates) {
            assertTrue(candidate.x() >= 0 && candidate.x() <= 25);
            assertTrue(candidate.z() >= 0 && candidate.z() <= 25);
        }
        assertEquals(List.of(new ChunkCandidate(10, 10)), RelocationPlanner.candidates(10, 10, 34, 8, 0, 32));
        assertEquals(1, RelocationPlanner.candidates(10, 10, 34, 8, 4, 1).size());
    }

    @Test
    void singleCandidateCellHasNoAlternative() {
        List<ChunkCandidate> candidates = RelocationPlanner.candidates(0, 0, 10, 9, 4, 32);
        assertEquals(List.of(new ChunkCandidate(0, 0)), candidates);
    }
}
