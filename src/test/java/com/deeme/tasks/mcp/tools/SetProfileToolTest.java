package com.deeme.tasks.mcp.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.managers.ConfigAPI;

class SetProfileToolTest {

    private static JsonObject parse(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    @Test
    void describesItself() {
        SetProfileTool tool = new SetProfileTool(mock(ConfigAPI.class));

        assertEquals("set_profile", tool.getName());
        assertEquals("Switch to a different config profile.", tool.getDescription());
        assertTrue(tool.getInputSchema().getAsJsonObject("properties").has("profile"));
    }

    @Test
    void aMissingProfileIsAnError() {
        SetProfileTool tool = new SetProfileTool(mock(ConfigAPI.class));

        assertTrue(parse(tool.call(Collections.emptyMap())).get("error").getAsString()
                .contains("profile"));
    }

    @Test
    void anUnknownProfileListsTheAvailableOnes() {
        ConfigAPI api = mock(ConfigAPI.class);
        when(api.getConfigProfiles()).thenReturn(Arrays.asList("default", "pvp"));

        JsonObject json = parse(new SetProfileTool(api).call(Collections.singletonMap("profile", "other")));

        assertTrue(json.get("error").getAsString().contains("default, pvp"));
        verify(api, never()).setConfigProfile("other");
    }

    @Test
    void switchesToAKnownProfile() {
        ConfigAPI api = mock(ConfigAPI.class);
        when(api.getConfigProfiles()).thenReturn(Arrays.asList("default", "pvp"));

        JsonObject json = parse(new SetProfileTool(api).call(Collections.singletonMap("profile", "pvp")));

        assertEquals("pvp", json.get("profile").getAsString());
        assertTrue(json.get("success").getAsBoolean());
        verify(api).setConfigProfile("pvp");
    }
}
