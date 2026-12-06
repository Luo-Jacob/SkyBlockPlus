package com.skyblockplus;

import com.skyblockplus.island.IslandGrid;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class IslandGridTest {
    @Test
    void spiralGridProducesUniqueCoords() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 500; i++) {
            int[] coords = IslandGrid.getGridCoords(i);
            String key = coords[0] + "," + coords[1];
            assertTrue(seen.add(key), "Duplicate grid coordinate at index " + i + ": " + key);
        }
        assertArrayEquals(new int[]{0, 0}, IslandGrid.getGridCoords(0));
    }

    @Test
    void blockCenterRoundTripsToGridCoord() {
        int spacing = 400;
        for (int i = 0; i < 100; i++) {
            int[] grid = IslandGrid.getGridCoords(i);
            int[] block = IslandGrid.getBlockCenter(i, spacing);
            assertEquals(grid[0], IslandGrid.toGridCoord(block[0] + 15.0, spacing));
            assertEquals(grid[1], IslandGrid.toGridCoord(block[1] - 22.0, spacing));
        }
    }
}
