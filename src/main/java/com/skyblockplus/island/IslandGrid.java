package com.skyblockplus.island;

public final class IslandGrid {
    private IslandGrid() {
    }

    /**
     * Deterministic spiral allocation starting from (0,0) at index 0.
     * Returns {gridX, gridZ}. Multiply by spacing to get block center coordinates.
     */
    public static int[] getGridCoords(int index) {
        if (index <= 0) {
            return new int[]{0, 0};
        }
        int x = 0;
        int z = 0;
        int dx = 1;
        int dz = 0;
        int segmentLength = 1;
        int segmentPassed = 0;

        for (int i = 0; i < index; i++) {
            x += dx;
            z += dz;
            segmentPassed++;
            if (segmentPassed == segmentLength) {
                segmentPassed = 0;
                int temp = dx;
                dx = -dz;
                dz = temp;
                if (dz == 0) {
                    segmentLength++;
                }
            }
        }
        return new int[]{x, z};
    }

    public static int[] getBlockCenter(int index, int spacing) {
        int[] grid = getGridCoords(index);
        return new int[]{grid[0] * spacing, grid[1] * spacing};
    }

    public static int toGridCoord(double blockCoord, int spacing) {
        return (int) Math.round(blockCoord / spacing);
    }
}
