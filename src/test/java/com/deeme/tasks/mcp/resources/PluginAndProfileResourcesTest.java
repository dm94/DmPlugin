package com.deeme.tasks.mcp.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.extensions.PluginInfo;
import eu.darkbot.api.managers.ConfigAPI;
import eu.darkbot.api.managers.ExtensionsAPI;

class PluginAndProfileResourcesTest {

    @Test
    void listsTheLoadedPlugins() {
        ExtensionsAPI extensions = mock(ExtensionsAPI.class);
        PluginInfo plugin = mock(PluginInfo.class);
        when(plugin.getName()).thenReturn("DmPlugin");
        when(plugin.getAuthor()).thenReturn("Deeme");
        doReturn(Collections.singletonList(plugin)).when(extensions).getPluginInfos();

        JsonObject json = JsonParser
                .parseString(new PluginResource(extensions).read("bot://plugins"))
                .getAsJsonObject();

        JsonObject loaded = json.getAsJsonArray("loaded").get(0).getAsJsonObject();
        assertEquals("DmPlugin", loaded.get("name").getAsString());
        assertEquals("Deeme", loaded.get("author").getAsString());
        assertFalse(loaded.has("version"));
    }

    @Test
    void listsTheConfigProfiles() {
        ConfigAPI config = mock(ConfigAPI.class);
        when(config.getConfigProfiles()).thenReturn(Arrays.asList("config", "pvp"));

        JsonObject json = JsonParser
                .parseString(new ProfileListResource(config).read("bot://profiles"))
                .getAsJsonObject();

        assertEquals(2, json.get("count").getAsInt());
        assertEquals("config", json.getAsJsonArray("profiles").get(0).getAsString());
        assertEquals("pvp", json.getAsJsonArray("profiles").get(1).getAsString());
    }
}
