package com.deeme.modules.guiexecutor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class StepTest {

    @Test
    void startsWithOneSecondAtTheTopLeft() {
        Step step = new Step();

        assertEquals(1, step.getX());
        assertEquals(1, step.getY());
        assertEquals(1, step.getSecondsToWait());
    }

    @Test
    void keepsTheConfiguredCoordinatesAndWait() {
        Step step = new Step();
        step.setX(800);
        step.setY(600);
        step.setSecondsToWait(5);

        assertEquals(800, step.getX());
        assertEquals(600, step.getY());
        assertEquals(5, step.getSecondsToWait());
    }

    @Test
    void printsItsValues() {
        Step step = new Step();
        step.setX(2);
        step.setY(3);
        step.setSecondsToWait(4);

        assertEquals("Step{x=2, y=3, secondsToWait=4}", step.toString());
    }
}
