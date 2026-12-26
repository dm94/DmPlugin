package com.deeme.tasks.mcp.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.game.stats.Stats;
import eu.darkbot.api.managers.BotAPI;
import eu.darkbot.api.managers.StatsAPI;

class StatsResourceTest {

    private static JsonObject read(StatsAPI stats, BotAPI bot) {
        return JsonParser.parseString(new StatsResource(stats, bot).read("bot://stats")).getAsJsonObject();
    }

    @Test
    void exposesTheGeneralStatisticsAndTheSessionEarnings() {
        StatsAPI stats = mock(StatsAPI.class);
        BotAPI bot = mock(BotAPI.class);

        StatsAPI.Stat credits = mock(StatsAPI.Stat.class);
        when(credits.getCurrent()).thenReturn(1000.0);
        when(credits.getEarned()).thenReturn(250.0);
        when(stats.getStat(Stats.General.CREDITS)).thenReturn(credits);

        when(stats.getPing()).thenReturn(42);
        when(stats.getRunningTime()).thenReturn(Duration.ofSeconds(3600));
        when(bot.getTickTime()).thenReturn(12.345);

        JsonObject json = read(stats, bot);

        JsonObject general = json.getAsJsonObject("general");
        assertEquals(1000, general.get("credits").getAsLong());
        assertFalse(general.has("uridium"));

        JsonObject performance = json.getAsJsonObject("performance");
        assertEquals(42, performance.get("ping").getAsInt());
        assertEquals(12.35, performance.get("tick_current").getAsDouble());

        assertEquals(3600, json.get("running_time_seconds").getAsLong());

        JsonObject earned = json.getAsJsonObject("earned_session");
        assertEquals(250.0, earned.get("credits").getAsDouble());
        assertFalse(earned.has("uridium"));
    }

    @Test
    void omitsMissingStatistics() {
        StatsAPI stats = mock(StatsAPI.class);
        BotAPI bot = mock(BotAPI.class);

        JsonObject json = read(stats, bot);

        assertTrue(json.getAsJsonObject("general").size() == 0);
        assertTrue(json.getAsJsonObject("earned_session").size() == 0);
        assertEquals(0, json.getAsJsonObject("performance").get("ping").getAsInt());
        assertEquals(0.0, json.getAsJsonObject("performance").get("tick_current").getAsDouble());
    }

    @Test
    void describesItself() {
        StatsResource resource = new StatsResource(mock(StatsAPI.class), mock(BotAPI.class));

        assertEquals("bot://stats", resource.getUri());
        assertEquals("Bot Statistics", resource.getName());
        assertTrue(resource.getDescription().contains("statistics"));
        assertEquals("application/json", resource.getMimeType());
    }
}
