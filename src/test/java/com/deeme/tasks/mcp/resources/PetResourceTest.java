package com.deeme.tasks.mcp.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.config.types.NpcInfo;
import eu.darkbot.api.game.enums.PetGear;
import eu.darkbot.api.game.other.Location;
import eu.darkbot.api.managers.PetAPI;

class PetResourceTest {

    private static PetAPI.PetStat stat(double current, double total) {
        PetAPI.PetStat stat = mock(PetAPI.PetStat.class);
        when(stat.getCurrent()).thenReturn(current);
        when(stat.getTotal()).thenReturn(total);
        return stat;
    }

    private static JsonObject read(PetAPI pet) {
        return JsonParser.parseString(new PetResource(pet).read("mcp://pet")).getAsJsonObject();
    }

    @Test
    void describesItself() {
        PetResource resource = new PetResource(mock(PetAPI.class));

        assertEquals("mcp://pet", resource.getUri());
        assertEquals("PET Status", resource.getName());
        assertTrue(resource.getDescription().contains("gear"));
        assertEquals("application/json", resource.getMimeType());
    }

    @Test
    void exposesGearLocatorAndStats() {
        PetAPI pet = mock(PetAPI.class);
        when(pet.isEnabled()).thenReturn(true);
        when(pet.isActive()).thenReturn(true);
        when(pet.isRepaired()).thenReturn(true);
        when(pet.getRepairCount()).thenReturn(3);
        when(pet.getGear()).thenReturn(PetGear.LOOTER);

        Location loc = mock(Location.class);
        when(loc.getX()).thenReturn(12.345);
        when(loc.getY()).thenReturn(67.89);
        when(pet.getLocatorNpcLoc()).thenReturn(Optional.of(loc));

        NpcInfo info = mock(NpcInfo.class);
        when(info.getShouldKill()).thenReturn(true);
        when(info.getPriority()).thenReturn(4);
        doReturn(Arrays.asList(info, null)).when(pet).getLocatorNpcs();

        PetAPI.PetStat petStat = stat(1.5, 10.0);
        for (PetAPI.Stat stat : PetAPI.Stat.values()) {
            when(pet.getStat(stat)).thenReturn(petStat);
        }

        JsonObject json = read(pet);

        assertTrue(json.get("enabled").getAsBoolean());
        assertEquals(3, json.get("repair_count").getAsInt());
        assertEquals(PetGear.LOOTER.getName(), json.get("gear_name").getAsString());
        assertEquals(12.35, json.getAsJsonObject("locator_ping").get("x").getAsDouble());
        assertEquals(4, json.getAsJsonArray("locator_npcs").get(0)
                .getAsJsonObject().get("priority").getAsInt());
        assertEquals(1.5, json.getAsJsonObject("stats").getAsJsonObject("hp")
                .get("current").getAsDouble());
    }

    @Test
    void aPetWithoutGearOrLocatorDataIsSafe() {
        PetAPI pet = mock(PetAPI.class);
        when(pet.getGear()).thenReturn(null);
        when(pet.getLocatorNpcLoc()).thenReturn(Optional.empty());
        doReturn(Collections.emptyList()).when(pet).getLocatorNpcs();

        JsonObject json = read(pet);

        assertFalse(json.has("gear_name"));
        assertFalse(json.has("locator_ping"));
        assertTrue(json.getAsJsonObject("stats").size() == 0);
        assertTrue(json.getAsJsonArray("locator_npcs").isEmpty());
    }
}
