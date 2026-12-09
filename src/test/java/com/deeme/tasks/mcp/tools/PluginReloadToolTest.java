package com.deeme.tasks.mcp.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.util.Collections;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.managers.BotAPI;

class PluginReloadToolTest {

    @Test
    void describesItself() {
        PluginReloadTool tool = new PluginReloadTool(mock(BotAPI.class));

        assertEquals("reload_plugins", tool.getName());
        assertTrue(tool.getDescription().contains("Reload"));
        assertEquals("object", tool.getInputSchema().get("type").getAsString());
    }

    @Test
    void aFailureIsReportedAsJson() {
        JsonObject json = JsonParser
                .parseString(new PluginReloadTool(mock(BotAPI.class)).call(Collections.emptyMap()))
                .getAsJsonObject();

        assertFalse(json.get("success").getAsBoolean());
        assertTrue(json.get("error").getAsString().contains("Failed to reload plugins"));
    }
}
