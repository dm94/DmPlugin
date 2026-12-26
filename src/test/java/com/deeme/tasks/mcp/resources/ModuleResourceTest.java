package com.deeme.tasks.mcp.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.extensions.Module;
import eu.darkbot.api.game.other.GameMap;
import eu.darkbot.api.managers.BotAPI;
import eu.darkbot.api.managers.StarSystemAPI;

class ModuleResourceTest {

    private static JsonObject read(BotAPI bot, StarSystemAPI starSystem) {
        return JsonParser.parseString(new ModuleResource(bot, starSystem).read("bot://module"))
                .getAsJsonObject();
    }

    @Test
    void describesItself() {
        ModuleResource resource = new ModuleResource(mock(BotAPI.class), mock(StarSystemAPI.class));

        assertEquals("bot://module", resource.getUri());
        assertEquals("Module Status", resource.getName());
        assertTrue(resource.getDescription().contains("module"));
        assertEquals("application/json", resource.getMimeType());
    }

    @Test
    void reportsTheRunningModule() {
        BotAPI bot = mock(BotAPI.class);
        StarSystemAPI starSystem = mock(StarSystemAPI.class);
        Module module = mock(Module.class);
        when(module.getStatus()).thenReturn("Killing");
        when(module.getStoppedStatus()).thenReturn("Idle");
        when(bot.getModule()).thenReturn(module);
        when(bot.isRunning()).thenReturn(true);
        GameMap map = mock(GameMap.class);
        when(map.getId()).thenReturn(7);
        when(map.getName()).thenReturn("7-1");
        when(starSystem.getCurrentMap()).thenReturn(map);

        JsonObject json = read(bot, starSystem);

        assertTrue(json.get("running").getAsBoolean());
        assertEquals("Killing", json.get("status").getAsString());
        assertEquals("Idle", json.get("stopped_status").getAsString());
        assertEquals("7-1", json.get("map_name").getAsString());
    }

    @Test
    void reportsNoModule() {
        JsonObject json = read(mock(BotAPI.class), mock(StarSystemAPI.class));

        assertEquals("(none)", json.get("module_name").getAsString());
        assertFalse(json.has("status"));
        assertFalse(json.has("map_id"));
    }

    @Test
    void omitsNullStatuses() {
        BotAPI bot = mock(BotAPI.class);
        when(bot.getModule()).thenReturn(mock(Module.class));

        JsonObject json = read(bot, mock(StarSystemAPI.class));

        assertFalse(json.has("status"));
        assertFalse(json.has("stopped_status"));
    }
}
