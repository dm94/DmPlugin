package com.deeme.modules.astral;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AvailableShipsTest {

    @Test
    void buildsTheShipIdOfEveryShip() {
        assertEquals("ship_zephyr", AvailableShips.ZEPHYR.getId());
        assertEquals("ship_diminisher", AvailableShips.DIMINISHER.getId());
        assertEquals("ship_sentinel", AvailableShips.SENTINEL.getId());
        assertEquals("ship_pusat", AvailableShips.PUSAT.getId());
    }

    @Test
    void exposesEveryShip() {
        assertEquals(4, AvailableShips.values().length);
    }
}
