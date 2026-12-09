package com.deeme.tasks.mcp.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.config.ConfigSetting;
import eu.darkbot.api.config.types.NpcInfo;
import eu.darkbot.api.managers.ConfigAPI;

class SetNpcConfigToolTest {

    private ConfigAPI api;
    private ConfigSetting<Map<String, NpcInfo>> setting;
    private Map<String, NpcInfo> npcInfos;
    private NpcInfo npc;
    private SetNpcConfigTool tool;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        api = mock(ConfigAPI.class);
        setting = mock(ConfigSetting.class);
        npcInfos = new HashMap<>();
        npc = mock(NpcInfo.class);
        npcInfos.put("Devolon", npc);
        when(setting.getValue()).thenReturn(npcInfos);
        doReturn(setting).when(api).requireConfig("loot.npc_infos");
        tool = new SetNpcConfigTool(api);
    }

    private JsonObject call(Map<String, Object> args) {
        return JsonParser.parseString(tool.call(args)).getAsJsonObject();
    }

    @Test
    void describesItself() {
        assertEquals("set_npc_config", tool.getName());
        assertTrue(tool.getDescription().contains("priority"));
        assertEquals("name", tool.getInputSchema().getAsJsonArray("required").get(0).getAsString());
    }

    @Test
    void aMissingNameIsAnError() {
        assertTrue(call(Collections.emptyMap()).get("error").getAsString().contains("name"));
    }

    @Test
    void updatesAllProvidedFields() {
        Map<String, Object> args = new HashMap<>();
        args.put("name", "Devolon");
        args.put("should_kill", true);
        args.put("priority", 2);
        args.put("radius", 350.5);

        JsonObject result = call(args);

        assertEquals("updated", result.get("action").getAsString());
        assertEquals(2, result.get("priority").getAsInt());
        assertEquals(350.5, result.get("radius").getAsDouble());
        assertTrue(result.get("should_kill").getAsBoolean());
        verify(npc).setShouldKill(true);
        verify(npc).setPriority(2);
        verify(npc).setRadius(350.5);
        verify(setting).setValue(npcInfos);
    }

    @Test
    void updatesOnlyThePriority() {
        Map<String, Object> args = new HashMap<>();
        args.put("name", "Devolon");
        args.put("priority", "7");

        JsonObject result = call(args);

        assertEquals(7, result.get("priority").getAsInt());
        assertFalse(result.has("radius"));
        verify(npc, never()).setRadius(org.mockito.ArgumentMatchers.anyDouble());
    }

    @Test
    void anUnknownNpcIsAnError() {
        JsonObject result = call(Collections.singletonMap("name", "Unknown"));

        assertTrue(result.get("error").getAsString().contains("not found"));
    }

    @Test
    void noFieldsMeansNothingToDo() {
        JsonObject result = call(Collections.singletonMap("name", "Devolon"));

        assertTrue(result.get("error").getAsString().contains("No configuration"));
    }

    @Test
    void removesAConfiguredNpc() {
        Map<String, Object> args = new HashMap<>();
        args.put("name", "Devolon");
        args.put("action", "remove");

        JsonObject result = call(args);

        assertEquals("removed", result.get("action").getAsString());
        assertFalse(npcInfos.containsKey("Devolon"));
        verify(setting).setValue(npcInfos);
    }

    @Test
    void removingAnUnknownNpcReportsNotFound() {
        Map<String, Object> args = new HashMap<>();
        args.put("name", "Other");
        args.put("action", "remove");

        assertEquals("not_found", call(args).get("action").getAsString());
        verify(setting, never()).setValue(org.mockito.ArgumentMatchers.anyMap());
    }
}
