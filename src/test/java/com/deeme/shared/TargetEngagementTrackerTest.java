package com.deeme.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;

import org.junit.jupiter.api.Test;

import eu.darkbot.api.game.entities.Ship;
import eu.darkbot.api.game.other.Health;
import eu.darkbot.api.managers.HeroAPI;

class TargetEngagementTrackerTest {

    /** Frees the one second check interval so the next call counts immediately. */
    private static void forceNextCheck(TargetEngagementTracker tracker) {
        try {
            Field nextCheck = TargetEngagementTracker.class.getDeclaredField("nextCheck");
            nextCheck.setAccessible(true);
            nextCheck.setLong(tracker, 0);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static Ship target(int id, Integer hp) {
        Ship ship = mock(Ship.class);
        when(ship.getId()).thenReturn(id);
        if (hp != null) {
            Health health = mock(Health.class);
            when(health.getHp()).thenReturn(hp);
            when(ship.getHealth()).thenReturn(health);
        }
        return ship;
    }

    @Test
    void dropsTheTargetAfterTheConfiguredSecondsWithoutOne() {
        TargetEngagementTracker tracker = new TargetEngagementTracker(mock(HeroAPI.class));

        assertTrue(tracker.isTimeOut(null, 1, 100));
        assertEquals("0/1", tracker.getStatus(1));
    }

    @Test
    void keepsWaitingWhileTheCounterHasNotExpired() {
        TargetEngagementTracker tracker = new TargetEngagementTracker(mock(HeroAPI.class));

        assertFalse(tracker.isTimeOut(null, 5, 100));
        assertEquals("1/5", tracker.getStatus(5));
    }

    @Test
    void aNewTargetStartsTheCounterAgain() {
        TargetEngagementTracker tracker = new TargetEngagementTracker(mock(HeroAPI.class));

        // Two checks without a target make the counter grow to 2/5
        assertFalse(tracker.isTimeOut(null, 5, 100));
        forceNextCheck(tracker);
        assertFalse(tracker.isTimeOut(null, 5, 100));
        assertEquals("2/5", tracker.getStatus(5));

        // A different target must restart the counter instead of keeping 2/5
        forceNextCheck(tracker);
        assertFalse(tracker.isTimeOut(target(7, 100), 5, 100));
        assertEquals("1/5", tracker.getStatus(5));
    }

    @Test
    void aNewTargetWithoutHealthCountsAsEngagedWhenTheHeroAttacksIt() {
        HeroAPI hero = mock(HeroAPI.class);
        Ship ship = target(7, null);
        when(hero.isAttacking(ship)).thenReturn(true);

        TargetEngagementTracker tracker = new TargetEngagementTracker(hero);

        assertFalse(tracker.isTimeOut(ship, 5, 100));
        assertEquals("0/5", tracker.getStatus(5));
    }

    @Test
    void aNewTargetWithoutHealthIsNotEngagedWhenTheHeroDoesNotAttackIt() {
        HeroAPI hero = mock(HeroAPI.class);
        Ship ship = target(7, null);
        when(hero.isAttacking(ship)).thenReturn(false);

        TargetEngagementTracker tracker = new TargetEngagementTracker(hero);

        assertFalse(tracker.isTimeOut(ship, 5, 100));
        assertEquals("1/5", tracker.getStatus(5));
    }

    @Test
    void resetClearsTheCounter() {
        TargetEngagementTracker tracker = new TargetEngagementTracker(mock(HeroAPI.class));
        tracker.isTimeOut(null, 5, 100);

        tracker.reset();

        assertEquals("0/5", tracker.getStatus(5));
    }

    @Test
    void aZeroSecondLimitExpiresImmediately() {
        TargetEngagementTracker tracker = new TargetEngagementTracker(mock(HeroAPI.class));

        assertTrue(tracker.isTimeOut(null, 0, 100));
    }
}
