package com.deeme.types.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MapDataTest {

    @Test
    void emptyDataPrintsNothing() {
        assertEquals("", new MapData().toString());
    }

    @Test
    void printsOnlyTheTimeWhenThereIsNoDeathLimit() {
        MapData data = new MapData();
        data.time = 30;

        assertEquals("T: 30 | ", data.toString());
    }

    @Test
    void printsOnlyTheDeathsWhenThereIsNoTimeLimit() {
        MapData data = new MapData();
        data.deaths = 4;

        assertEquals("D: 4", data.toString());
    }

    @Test
    void printsBothLimits() {
        MapData data = new MapData();
        data.time = 15;
        data.deaths = 2;

        assertEquals("T: 15 | D: 2", data.toString());
    }
}
