package com.deeme.tasks.mcp.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.config.ConfigSetting;
import eu.darkbot.api.config.types.NpcInfo;
import eu.darkbot.api.game.items.SelectableItem;
import eu.darkbot.api.managers.ConfigAPI;

class NpcConfigResourceTest {

    private ConfigAPI api;
    private ConfigSetting<Map<String, NpcInfo>> setting;
    private Map<String, NpcInfo> npcInfos;
    private NpcConfigResource resource;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        api = mock(ConfigAPI.class);
        setting = mock(ConfigSetting.class);
        npcInfos = new LinkedHashMap<>();
        when(setting.getValue()).thenReturn(npcInfos);
        doReturn(setting).when(api).requireConfig("loot.npc_infos");
        resource = new NpcConfigResource(api);
    }

    private JsonObject read(String uri) {
        return JsonParser.parseString(resource.read(uri)).getAsJsonObject();
    }

    private static NpcInfo info() {
        NpcInfo info = mock(NpcInfo.class);
        when(info.getShouldKill()).thenReturn(true);
        when(info.getPriority()).thenReturn(2);
        when(info.getRadius()).thenReturn(300.0);
        when(info.getAmmo()).thenReturn(Optional.empty());
        when(info.getFormation()).thenReturn(Optional.empty());
        when(info.getMapIds()).thenReturn(new LinkedHashSet<>(Arrays.asList(1, 2)));
        return info;
    }

    @Test
    void describesItself() {
        assertEquals("bot://config/npc", resource.getUri());
        assertEquals("NPC Config", resource.getName());
        assertTrue(resource.getDescription().contains("loot.npc_infos"));
        assertEquals("application/json", resource.getMimeType());
    }

    @Test
    void anEmptyConfigListsNoNpcs() {
        JsonObject json = read("bot://config/npc");

        assertEquals(0, json.get("npc_count").getAsInt());
        assertTrue(json.getAsJsonArray("npcs").isEmpty());
    }

    @Test
    void aNullConfigReturnsAnEmptyList() {
        when(setting.getValue()).thenReturn(null);

        JsonObject json = read("bot://config/npc");

        assertEquals(0, json.get("npc_count").getAsInt());
    }

    @Test
    void listsEveryConfiguredNpc() {
        npcInfos.put("Devolon", info());

        JsonObject json = read("bot://config/npc");
        JsonObject npc = json.getAsJsonArray("npcs").get(0).getAsJsonObject();

        assertEquals(1, json.get("npc_count").getAsInt());
        assertEquals("Devolon", npc.get("name").getAsString());
        assertTrue(npc.get("should_kill").getAsBoolean());
        assertEquals(2, npc.get("priority").getAsInt());
        assertEquals(300.0, npc.get("radius").getAsDouble());
        assertFalse(npc.has("ammo"));
    }

    @Test
    void listsAmmoAndFormationWhenPresent() {
        NpcInfo info = info();
        SelectableItem.Laser ammo = SelectableItem.Laser.values()[0];
        when(info.getAmmo()).thenReturn(Optional.of(ammo));
        when(info.getFormation()).thenReturn(Optional.of(SelectableItem.Formation.DIAMOND));
        npcInfos.put("Devolon", info);

        JsonObject npc = read("bot://config/npc").getAsJsonArray("npcs").get(0).getAsJsonObject();

        assertEquals(ammo.getId(), npc.get("ammo").getAsString());
        assertEquals(SelectableItem.Formation.DIAMOND.getId(), npc.get("formation").getAsString());
    }

    @Test
    void aNullEntryIsStillListed() {
        npcInfos.put("Broken", null);

        JsonObject npc = read("bot://config/npc").getAsJsonArray("npcs").get(0).getAsJsonObject();

        assertEquals("Broken", npc.get("name").getAsString());
        assertFalse(npc.has("priority"));
    }

    @Test
    void detailsANamedNpcFromThePath() {
        npcInfos.put("Devolon", info());

        JsonObject json = read("bot://config/npc/Devolon");

        assertTrue(json.get("configured").getAsBoolean());
        assertEquals("Devolon", json.get("name").getAsString());
        assertEquals(2, json.getAsJsonArray("map_ids").size());
    }

    @Test
    void detailsANamedNpcFromTheQuery() {
        npcInfos.put("Devolon", info());

        JsonObject json = read("bot://config/npc?name=Devolon");

        assertTrue(json.get("configured").getAsBoolean());
    }

    @Test
    void anUnknownNpcIsReported() {
        JsonObject json = read("bot://config/npc/Unknown");

        assertFalse(json.get("configured").getAsBoolean());
        assertTrue(json.get("message").getAsString().contains("not found"));
    }
}
