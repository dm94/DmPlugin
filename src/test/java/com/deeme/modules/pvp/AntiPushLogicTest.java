package com.deeme.modules.pvp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

class AntiPushLogicTest {

    private static AntiPushLogic logic(AntiPush config) {
        return new AntiPushLogic(null, null, config);
    }

    @Test
    void returnsNothingWhenDisabled() {
        AntiPush config = new AntiPush();
        config.enable = false;
        config.maxKills = 1;
        config.playersKilled.addAll(Arrays.asList(1, 1, 1));

        assertTrue(logic(config).getIgnoredPlayers().isEmpty());
    }

    @Test
    void ignoresPlayersKilledAtLeastTheConfiguredTimes() {
        AntiPush config = new AntiPush();
        config.enable = true;
        config.maxKills = 3;
        config.playersKilled.addAll(Arrays.asList(7, 7, 7, 8, 8));

        assertEquals(Arrays.asList(7), logic(config).getIgnoredPlayers());
    }

    @Test
    void reportsEachPlayerOnlyOnce() {
        AntiPush config = new AntiPush();
        config.enable = true;
        config.maxKills = 2;
        config.playersKilled.addAll(Arrays.asList(4, 4, 5, 5));

        assertEquals(Arrays.asList(4, 5), logic(config).getIgnoredPlayers());
    }

    @Test
    void noKillsMeansNobodyIsIgnored() {
        AntiPush config = new AntiPush();
        config.enable = true;
        config.maxKills = 1;

        assertTrue(logic(config).getIgnoredPlayers().isEmpty());
    }
}
