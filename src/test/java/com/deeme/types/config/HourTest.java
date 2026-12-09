package com.deeme.types.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HourTest {

    @Test
    void everyDayStartsWithTheFirstProfile() {
        Hour hour = new Hour();

        assertEquals("P1", hour.mon);
        assertEquals("P1", hour.tue);
        assertEquals("P1", hour.wed);
        assertEquals("P1", hour.thu);
        assertEquals("P1", hour.fri);
        assertEquals("P1", hour.sat);
        assertEquals("P1", hour.sun);
    }

    @Test
    void printsNothingInTheEditor() {
        assertEquals("", new Hour().toString());
    }
}
