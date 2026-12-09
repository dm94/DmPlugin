package com.deeme.tasks.mcp.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.game.enums.ReviveLocation;
import eu.darkbot.api.game.other.Locatable;
import eu.darkbot.api.managers.RepairAPI;

class RepairResourceTest {

    private static JsonObject read(RepairAPI repair) {
        return JsonParser.parseString(new RepairResource(repair).read("mcp://repair")).getAsJsonObject();
    }

    @Test
    void exposesDeathsAndTheLastDestroyer() {
        RepairAPI repair = mock(RepairAPI.class);
        when(repair.getDeathAmount()).thenReturn(3);
        when(repair.isDestroyed()).thenReturn(true);
        when(repair.getLastDestroyerName()).thenReturn("Reaper");
        when(repair.isAvailableIn(any())).thenReturn(-1);

        JsonObject json = read(repair);

        assertEquals(3, json.get("deaths").getAsInt());
        assertTrue(json.get("destroyed").getAsBoolean());
        assertEquals("Reaper", json.get("last_destroyer").getAsString());
        assertFalse(json.has("last_death_time"));
        assertFalse(json.has("last_death_location"));
    }

    @Test
    void omitsTheDestroyerWhenThereIsNone() {
        RepairAPI repair = mock(RepairAPI.class);
        when(repair.getLastDestroyerName()).thenReturn(null);
        when(repair.isAvailableIn(any())).thenReturn(-1);

        JsonObject json = read(repair);

        assertFalse(json.has("last_destroyer"));
    }

    @Test
    void exposesTheLastDeathTimeAndLocation() {
        RepairAPI repair = mock(RepairAPI.class);
        when(repair.getLastDeathTime()).thenReturn(Instant.ofEpochSecond(1000));
        Locatable location = mock(Locatable.class);
        when(location.getX()).thenReturn(500.98765);
        when(location.getY()).thenReturn(-20.0);
        when(repair.getLastDeathLocation()).thenReturn(location);
        when(repair.isAvailableIn(any())).thenReturn(-1);

        JsonObject json = read(repair);

        assertEquals("1970-01-01T00:16:40Z", json.get("last_death_time").getAsString());
        assertEquals(1000, json.get("last_death_epoch").getAsLong());
        JsonObject loc = json.getAsJsonObject("last_death_location");
        assertEquals(500.99, loc.get("x").getAsDouble());
        assertEquals(-20.0, loc.get("y").getAsDouble());
    }

    @Test
    void onlyListsTheAvailableReviveLocations() {
        RepairAPI repair = mock(RepairAPI.class);
        ReviveLocation ready = ReviveLocation.valueOf("BASE");
        ReviveLocation waiting = ReviveLocation.valueOf("PORTAL");
        when(repair.isAvailableIn(any())).thenReturn(-1);
        when(repair.isAvailableIn(ready)).thenReturn(0);
        when(repair.isAvailableIn(waiting)).thenReturn(30);

        JsonObject revive = read(repair).getAsJsonObject("revive_locations");

        assertEquals(2, revive.size());
        assertTrue(revive.getAsJsonObject("BASE").get("ready").getAsBoolean());
        assertEquals(0, revive.getAsJsonObject("BASE").get("available_in_seconds").getAsInt());
        assertFalse(revive.getAsJsonObject("PORTAL").get("ready").getAsBoolean());
        assertEquals(30, revive.getAsJsonObject("PORTAL").get("available_in_seconds").getAsInt());
    }
}
