package com.deeme.tasks.mcp.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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

import eu.darkbot.api.PluginAPI;
import eu.darkbot.api.config.ConfigSetting;
import eu.darkbot.api.extensions.Module;
import eu.darkbot.api.game.entities.Npc;
import eu.darkbot.api.game.entities.Pet;
import eu.darkbot.api.managers.AttackAPI;
import eu.darkbot.api.managers.BotAPI;
import eu.darkbot.api.managers.ConfigAPI;
import eu.darkbot.api.managers.EntitiesAPI;
import eu.darkbot.api.managers.HeroAPI;
import eu.darkbot.api.managers.MovementAPI;

class AttackEntityToolTest {

    private PluginAPI api;
    private BotAPI bot;
    private EntitiesAPI entities;
    private AttackEntityTool tool;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        api = mock(PluginAPI.class);
        bot = mock(BotAPI.class);
        entities = mock(EntitiesAPI.class);

        ConfigAPI configApi = mock(ConfigAPI.class);
        ConfigSetting<Integer> maxCircle = mock(ConfigSetting.class);
        doReturn(maxCircle).when(configApi).requireConfig("loot.max_circle_iterations");
        when(api.requireAPI(HeroAPI.class)).thenReturn(mock(HeroAPI.class));
        when(api.requireAPI(AttackAPI.class)).thenReturn(mock(AttackAPI.class));
        when(api.requireAPI(EntitiesAPI.class)).thenReturn(entities);
        when(api.requireAPI(MovementAPI.class)).thenReturn(mock(MovementAPI.class));
        when(api.requireAPI(ConfigAPI.class)).thenReturn(configApi);

        tool = new AttackEntityTool(api, bot, entities);
    }

    private JsonObject call(Map<String, Object> args) {
        return JsonParser.parseString(tool.call(args)).getAsJsonObject();
    }

    @Test
    void describesItself() {
        assertEquals("attack_entity", tool.getName());
        assertTrue(tool.getDescription().contains("timeout"));
        assertTrue(tool.getInputSchema().getAsJsonObject("properties").has("entity_id"));
    }

    @Test
    void stopWhenNothingIsHuntingIsIdle() {
        Module other = mock(Module.class);
        when(bot.getModule()).thenReturn(other);

        JsonObject result = call(Collections.singletonMap("action", "stop"));

        assertFalse(result.get("was_hunting").getAsBoolean());
        assertEquals("idle", result.get("status").getAsString());
    }

    @Test
    void stopAbortsAnActiveHunter() {
        com.deeme.tasks.mcp.modules.TargetKillerModule hunter = mock(
                com.deeme.tasks.mcp.modules.TargetKillerModule.class);
        when(bot.getModule()).thenReturn(hunter);

        JsonObject result = call(Collections.singletonMap("action", "stop"));

        verify(hunter).stop();
        assertTrue(result.get("was_hunting").getAsBoolean());
        assertEquals("aborted", result.get("status").getAsString());
    }

    @Test
    void anUnknownActionIsRejected() {
        assertTrue(call(Collections.singletonMap("action", "dance"))
                .get("error").getAsString().contains("Unknown action"));
    }

    @Test
    void attackRequiresAnEntityId() {
        assertTrue(call(Collections.emptyMap()).get("error").getAsString().contains("entity_id"));
        assertTrue(call(Collections.singletonMap("entity_id", "abc"))
                .get("error").getAsString().contains("entity_id"));
    }

    @Test
    void anEntityThatIsNotOnTheMapIsReported() {
        Npc npc = mock(Npc.class);
        when(npc.getId()).thenReturn(1);
        doReturn(Collections.singletonList(npc)).when(entities).getNpcs();

        JsonObject result = call(Collections.singletonMap("entity_id", 77));

        assertTrue(result.get("error").getAsString().contains("No entity"));
        verify(bot, never()).setModule(any());
    }

    @Test
    void attacksAnNpcWithATimeout() {
        Npc npc = mock(Npc.class);
        when(npc.getId()).thenReturn(77);
        doReturn(Collections.singletonList(npc)).when(entities).getNpcs();
        doReturn(Collections.emptyList()).when(entities).getPlayers();
        doReturn(Collections.emptyList()).when(entities).getPets();
        when(bot.getModule()).thenReturn(mock(Module.class));

        Map<String, Object> args = new HashMap<>();
        args.put("entity_id", 77);
        args.put("timeout_seconds", 30);

        JsonObject result = call(args);

        assertEquals("attack", result.get("action").getAsString());
        assertEquals("npc", result.get("entity_type").getAsString());
        assertEquals(30, result.get("timeout_seconds").getAsLong());
        assertEquals("hunting", result.get("status").getAsString());
        verify(bot).setModule(any(Module.class));
    }

    @Test
    void attacksAPet() {
        Pet pet = mock(Pet.class);
        when(pet.getId()).thenReturn(5);
        doReturn(Collections.emptyList()).when(entities).getNpcs();
        doReturn(Collections.emptyList()).when(entities).getPlayers();
        doReturn(Collections.singletonList(pet)).when(entities).getPets();
        when(bot.getModule()).thenReturn(mock(Module.class));

        JsonObject result = call(Collections.singletonMap("entity_id", 5));

        assertEquals("pet", result.get("entity_type").getAsString());
        assertEquals(AttackEntityTool.DEFAULT_TIMEOUT_SECONDS,
                result.get("timeout_seconds").getAsLong());
    }

    @Test
    void aHugeTimeoutIsClamped() {
        Npc npc = mock(Npc.class);
        when(npc.getId()).thenReturn(1);
        doReturn(Collections.singletonList(npc)).when(entities).getNpcs();
        when(bot.getModule()).thenReturn(mock(Module.class));

        Map<String, Object> args = new HashMap<>();
        args.put("entity_id", 1);
        args.put("timeout_seconds", 999999);

        assertEquals(AttackEntityTool.MAX_TIMEOUT_SECONDS,
                call(args).get("timeout_seconds").getAsLong());
    }
}
