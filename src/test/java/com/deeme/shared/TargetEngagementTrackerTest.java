package com.deeme.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import eu.darkbot.api.game.entities.Ship;
import eu.darkbot.api.game.other.Health;
import eu.darkbot.api.managers.HeroAPI;

class TargetEngagementTrackerTest {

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
        HeroAPI hero = mock(HeroAPI.class);
        TargetEngagementTracker tracker = new TargetEngagementTracker(hero);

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
