package com.mamiyaotaru.voxelmap.map3d;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ObliqueMapViewTest {
    @Test
    void cellStaysWithinTwoPixels() {
        for (double scale = ObliqueMapView.MIN_ZOOM; scale <= 40.0; scale *= 1.1) {
            int cell = ObliqueMapView.cellFor(scale);
            assertEquals(1, Integer.bitCount(cell));
            assertTrue(cell == 1 || cell * scale <= 2.0);
            assertTrue(cell * 2 * scale > 2.0);
        }
    }

    @Test
    void twoOppositeFreeSidesPerQuarter() {
        int all = 0;
        for (int quarter = 0; quarter < 4; quarter++) {
            int mask = ObliqueMapView.visibleSides(quarter);
            assertEquals(2, Integer.bitCount(mask));
            all |= mask;
        }
        assertEquals(4, Integer.bitCount(all));
    }

    @Test
    void olderBuildOfSameSpecDoesNotClearNewerInFlightEntry() {
        ObliqueMapView.Spec a = new ObliqueMapView.Spec(true, 1, -1, true, Integer.MAX_VALUE, 0);
        java.util.Map<Long, ObliqueMapView.InFlight> inFlight = new java.util.HashMap<>();
        inFlight.put(7L, new ObliqueMapView.InFlight(a, 3));
        inFlight.remove(7L, new ObliqueMapView.InFlight(a, 1));
        assertEquals(3, inFlight.get(7L).id());
        inFlight.remove(7L, new ObliqueMapView.InFlight(a, 3));
        assertTrue(inFlight.isEmpty());
    }
}
