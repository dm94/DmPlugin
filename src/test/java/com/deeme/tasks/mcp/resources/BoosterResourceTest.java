package com.deeme.tasks.mcp.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.managers.BoosterAPI;

class BoosterResourceTest {

    private static BoosterAPI.Booster booster(String category, String name, double amount, double remaining,
            BoosterAPI.Type type, String small) {
        BoosterAPI.Booster booster = mock(BoosterAPI.Booster.class);
        when(booster.getCategory()).thenReturn(category);
        when(booster.getName()).thenReturn(name);
        when(booster.getAmount()).thenReturn(amount);
        when(booster.getRemainingTime()).thenReturn(remaining);
        when(booster.getType()).thenReturn(type);
        when(booster.getSmall()).thenReturn(small);
        return booster;
    }

    private static JsonObject read(BoosterAPI boosters) {
        return JsonParser.parseString(new BoosterResource(boosters).read("mcp://boosters")).getAsJsonObject();
    }

    @Test
    void listsActiveBoostersWithTheirPercentages() {
        BoosterAPI boosters = mock(BoosterAPI.class);
        doReturn(Collections.singletonList(
                booster("DMG", "Damage booster", 0.1234, 59.999, BoosterAPI.Type.DAMAGE, "DMG")))
                .when(boosters).getBoosters();

        JsonObject json = read(boosters);

        assertEquals(1, json.get("count").getAsInt());
        JsonObject entry = json.getAsJsonArray("boosters").get(0).getAsJsonObject();
        assertEquals("DMG", entry.get("category").getAsString());
        assertEquals("Damage booster", entry.get("name").getAsString());
        assertEquals(12.34, entry.get("amount_percent").getAsDouble());
        assertEquals(60.0, entry.get("remaining_seconds").getAsDouble());
        assertEquals("DAMAGE", entry.get("type").getAsString());
        assertEquals("DMG", entry.get("short").getAsString());
    }

    @Test
    void skipsNullBoostersAndBoostersWithoutType() {
        BoosterAPI boosters = mock(BoosterAPI.class);
        doReturn(Arrays.asList(
                null,
                booster("HP", "Repair", 0.5, 10, null, null)))
                .when(boosters).getBoosters();

        JsonObject json = read(boosters);

        assertEquals(1, json.get("count").getAsInt());
        JsonObject entry = json.getAsJsonArray("boosters").get(0).getAsJsonObject();
        assertFalse(entry.has("type"));
        assertFalse(entry.has("short"));
    }

    @Test
    void handlesAnEmptyList() {
        BoosterAPI boosters = mock(BoosterAPI.class);
        when(boosters.getBoosters()).thenReturn(Collections.emptyList());

        JsonObject json = read(boosters);

        assertEquals(0, json.get("count").getAsInt());
        JsonArray entries = json.getAsJsonArray("boosters");
        assertEquals(0, entries.size());
    }

    @Test
    void describesItself() {
        BoosterResource resource = new BoosterResource(mock(BoosterAPI.class));

        assertEquals("mcp://boosters", resource.getUri());
        assertEquals("Active Boosters", resource.getName());
    }
}
