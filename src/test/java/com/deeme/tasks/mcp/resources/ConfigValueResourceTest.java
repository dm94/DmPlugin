package com.deeme.tasks.mcp.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.extensions.Module;
import eu.darkbot.api.managers.BotAPI;
import eu.darkbot.api.managers.ConfigAPI;

class ConfigValueResourceTest {

    private static JsonObject read(ConfigAPI api, BotAPI bot, String uri) {
        return JsonParser.parseString(new ConfigValueResource(api, bot).read(uri)).getAsJsonObject();
    }

    @Test
    void describesItself() {
        ConfigValueResource resource = new ConfigValueResource(mock(ConfigAPI.class), mock(BotAPI.class));

        assertEquals("bot://config/value", resource.getUri());
        assertEquals("Config Value", resource.getName());
        assertTrue(resource.getDescription().contains("dot-separated"));
        assertEquals("application/json", resource.getMimeType());
    }

    @Test
    void withoutAPathItReportsTheModuleStatus() {
        BotAPI bot = mock(BotAPI.class);
        when(bot.getModule()).thenReturn(mock(Module.class));
        when(bot.isRunning()).thenReturn(true);

        JsonObject json = read(mock(ConfigAPI.class), bot, "bot://config/value");

        assertTrue(json.get("module").getAsString().contains("Module"));
        assertTrue(json.get("running").getAsBoolean());
    }

    @Test
    void withoutAModuleItSaysNone() {
        JsonObject json = read(mock(ConfigAPI.class), mock(BotAPI.class), "bot://config/value");

        assertEquals("(none)", json.get("module").getAsString());
        assertFalse(json.get("running").getAsBoolean());
    }

    @Test
    void readsAPathFromTheQuery() {
        ConfigAPI api = mock(ConfigAPI.class);
        doReturn(42).when(api).getConfigValue("general.speed");

        JsonObject json = read(api, mock(BotAPI.class), "bot://config/value?path=general.speed");

        assertEquals("general.speed", json.get("path").getAsString());
        assertEquals(42, json.get("value").getAsInt());
    }

    @Test
    void readsAPathFromTheUriSegment() {
        ConfigAPI api = mock(ConfigAPI.class);
        doReturn(true).when(api).getConfigValue("general.auto");

        JsonObject json = read(api, mock(BotAPI.class), "bot://config/value/general.auto?x=1");

        assertTrue(json.get("value").getAsBoolean());
    }

    @Test
    void anUnknownPathIsAnError() {
        ConfigAPI api = mock(ConfigAPI.class);
        doThrow(new IllegalStateException("missing")).when(api).getConfigValue("nope");

        JsonObject json = read(api, mock(BotAPI.class), "bot://config/value?path=nope");

        assertTrue(json.get("error").getAsString().contains("Path not found"));
        assertEquals("missing", json.get("details").getAsString());
    }
}
