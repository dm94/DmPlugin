package com.deeme.tasks.mcp.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.managers.NpcEventAPI;
import eu.darkbot.api.managers.NpcEventAPI.EventType;
import eu.darkbot.api.managers.NpcEventAPI.NpcEvent;

class NpcEventResourceTest {

    private static JsonObject read(NpcEventAPI api) {
        return JsonParser.parseString(new NpcEventResource(api).read("mcp://npc_event")).getAsJsonObject();
    }

    private static NpcEvent event() {
        NpcEvent event = mock(NpcEvent.class);
        when(event.getStatus()).thenReturn(NpcEvent.Status.values()[0]);
        when(event.getRemainingTime()).thenReturn(1234.567);
        when(event.getEventName()).thenReturn("Invasion");
        when(event.getEventId()).thenReturn("ev-1");
        when(event.getEventDescription()).thenReturn("An invasion");
        when(event.npcLeft()).thenReturn(5);
        when(event.bossNpcLeft()).thenReturn(1);
        return event;
    }

    @Test
    void describesItself() {
        NpcEventResource resource = new NpcEventResource(mock(NpcEventAPI.class));

        assertEquals("mcp://npc_event", resource.getUri());
        assertEquals("NPC Event", resource.getName());
        assertTrue(resource.getDescription().contains("event"));
        assertEquals("application/json", resource.getMimeType());
    }

    @Test
    void reportsBothEvents() {
        NpcEventAPI api = mock(NpcEventAPI.class);
        NpcEvent event = event();
        when(api.getEvent(EventType.GENERIC)).thenReturn(event);
        when(api.getEvent(EventType.AGATUS)).thenReturn(event);

        JsonObject json = read(api);
        JsonObject generic = json.getAsJsonObject("generic");

        assertTrue(generic.get("available").getAsBoolean());
        assertEquals("Invasion", generic.get("name").getAsString());
        assertEquals("ev-1", generic.get("event_id").getAsString());
        assertEquals(1234.57, generic.get("remaining_seconds").getAsDouble());
        assertEquals(5, generic.get("npc_left").getAsInt());
        assertEquals(1, generic.get("boss_npc_left").getAsInt());
        assertTrue(json.getAsJsonObject("agatus").get("available").getAsBoolean());
    }

    @Test
    void aMissingEventIsNotAvailable() {
        NpcEventAPI api = mock(NpcEventAPI.class);
        when(api.getEvent(EventType.GENERIC)).thenReturn(null);
        when(api.getEvent(EventType.AGATUS)).thenReturn(null);

        JsonObject json = read(api);

        assertFalse(json.getAsJsonObject("generic").get("available").getAsBoolean());
        assertFalse(json.getAsJsonObject("agatus").get("available").getAsBoolean());
    }

    @Test
    void optionalEventFieldsAreOmitted() {
        NpcEventAPI api = mock(NpcEventAPI.class);
        NpcEvent event = mock(NpcEvent.class);
        when(api.getEvent(EventType.GENERIC)).thenReturn(event);

        JsonObject generic = read(api).getAsJsonObject("generic");

        assertTrue(generic.get("available").getAsBoolean());
        assertFalse(generic.has("status"));
        assertFalse(generic.has("name"));
        assertFalse(generic.has("event_id"));
        assertFalse(generic.has("description"));
    }
}
