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

import eu.darkbot.api.game.entities.Box;
import eu.darkbot.api.game.entities.Mine;
import eu.darkbot.api.game.entities.Npc;
import eu.darkbot.api.game.entities.Pet;
import eu.darkbot.api.game.entities.Player;
import eu.darkbot.api.game.entities.Portal;
import eu.darkbot.api.game.enums.PortalType;
import eu.darkbot.api.game.items.SelectableItem.Formation;
import eu.darkbot.api.game.other.GameMap;
import eu.darkbot.api.managers.EntitiesAPI;

class EntitiesResourceTest {

    private static EntitiesAPI entities() {
        return mock(EntitiesAPI.class);
    }

    private static Npc npc(int id) {
        Npc n = mock(Npc.class);
        when(n.getId()).thenReturn(id);
        when(n.getX()).thenReturn(10.5);
        when(n.getY()).thenReturn(20.25);
        when(n.isValid()).thenReturn(true);
        when(n.getShipId()).thenReturn(7);
        when(n.isInvisible()).thenReturn(false);
        when(n.isMoving()).thenReturn(true);
        when(n.getNpcId()).thenReturn(99);
        return n;
    }

    private static Player player(int id) {
        Player p = mock(Player.class);
        when(p.getId()).thenReturn(id);
        when(p.getX()).thenReturn(1.0);
        when(p.getY()).thenReturn(2.0);
        when(p.isValid()).thenReturn(true);
        when(p.getShipType()).thenReturn("vedett");
        when(p.hasPet()).thenReturn(true);
        when(p.getFormation()).thenReturn(Formation.DIAMOND);
        return p;
    }

    private static Pet pet(int id) {
        Pet p = mock(Pet.class);
        when(p.getId()).thenReturn(id);
        when(p.getLevel()).thenReturn(3);
        when(p.getOwnerId()).thenReturn(5);
        return p;
    }

    private static Box box(int id) {
        Box b = mock(Box.class);
        when(b.getId()).thenReturn(id);
        when(b.getTypeName()).thenReturn("cargo");
        when(b.getHash()).thenReturn("abcd");
        return b;
    }

    private static Mine mine(int id) {
        Mine m = mock(Mine.class);
        when(m.getId()).thenReturn(id);
        return m;
    }

    private static Portal portal(int id) {
        Portal p = mock(Portal.class);
        when(p.getId()).thenReturn(id);
        when(p.getTypeId()).thenReturn(4);
        when(p.getPortalType()).thenReturn(PortalType.STANDARD);
        when(p.isJumping()).thenReturn(true);
        GameMap map = mock(GameMap.class);
        when(map.getId()).thenReturn(100);
        when(map.getName()).thenReturn("Home");
        when(p.getTargetMap()).thenReturn(Optional.of(map));
        return p;
    }

    private static EntitiesAPI populated() {
        EntitiesAPI api = entities();
        doReturn(Collections.singletonList(npc(1))).when(api).getNpcs();
        doReturn(Collections.singletonList(player(2))).when(api).getPlayers();
        doReturn(Collections.singletonList(pet(3))).when(api).getPets();
        doReturn(Collections.singletonList(box(4))).when(api).getBoxes();
        doReturn(Collections.singletonList(mine(5))).when(api).getMines();
        doReturn(Collections.singletonList(portal(6))).when(api).getPortals();
        return api;
    }

    private static JsonObject read(EntitiesAPI api, String uri) {
        return JsonParser.parseString(new EntitiesResource(api).read(uri)).getAsJsonObject();
    }

    @Test
    void describesItself() {
        EntitiesResource resource = new EntitiesResource(entities());

        assertEquals("mcp://entities", resource.getUri());
        assertEquals("Map Entities", resource.getName());
        assertTrue(resource.getDescription().contains("limit"));
        assertEquals("application/json", resource.getMimeType());
    }

    @Test
    void returnsEveryEntityTypeByDefault() {
        JsonObject json = read(populated(), "mcp://entities");

        assertEquals(6, json.getAsJsonArray("entities").size());
        assertEquals(6, json.get("returned").getAsInt());
        assertEquals(1, json.get("npc_count").getAsInt());
        assertEquals(1, json.get("player_count").getAsInt());
        assertEquals(1, json.get("pet_count").getAsInt());
        assertEquals(1, json.get("box_count").getAsInt());
        assertEquals(1, json.get("mine_count").getAsInt());
        assertEquals(1, json.get("portal_count").getAsInt());
    }

    @Test
    void detailsEachEntityType() {
        JsonObject json = read(populated(), "mcp://entities");

        JsonObject npc = json.getAsJsonArray("entities").get(0).getAsJsonObject();
        assertEquals("npc", npc.get("type").getAsString());
        assertEquals(99, npc.getAsJsonObject("details").get("npc_id").getAsInt());
        assertEquals(10.5, npc.get("x").getAsDouble());

        JsonObject player = json.getAsJsonArray("entities").get(1).getAsJsonObject();
        assertEquals("player", player.get("type").getAsString());
        assertEquals("vedett", player.getAsJsonObject("details").get("ship_type").getAsString());
        assertEquals("DIAMOND", player.getAsJsonObject("details").get("formation").getAsString());

        JsonObject pet = json.getAsJsonArray("entities").get(2).getAsJsonObject();
        assertEquals(3, pet.get("level").getAsInt());
        assertEquals(5, pet.get("owner_id").getAsInt());

        JsonObject box = json.getAsJsonArray("entities").get(3).getAsJsonObject();
        assertEquals("cargo", box.get("type_name").getAsString());
        assertEquals("abcd", box.get("hash").getAsString());

        JsonObject portal = json.getAsJsonArray("entities").get(5).getAsJsonObject();
        assertEquals(4, portal.get("type_id").getAsInt());
        assertEquals("STANDARD", portal.get("portal_type").getAsString());
        assertEquals("Home", portal.get("target_map_name").getAsString());
        assertTrue(portal.get("jumping").getAsBoolean());
    }

    @Test
    void filtersByType() {
        JsonObject json = read(populated(), "mcp://entities?type=npcs&limit=10");

        assertEquals(1, json.getAsJsonArray("entities").size());
        assertFalse(json.has("player_count"));
        assertEquals("npc", json.getAsJsonArray("entities").get(0).getAsJsonObject()
                .get("type").getAsString());

        JsonObject ports = read(populated(), "mcp://entities?type=portals");
        assertEquals(1, ports.getAsJsonArray("entities").size());
    }

    @Test
    void respectsTheLimit() {
        EntitiesAPI api = entities();
        doReturn(Arrays.asList(npc(1), npc(2), npc(3))).when(api).getNpcs();

        JsonObject json = read(api, "mcp://entities?type=npcs&limit=2");

        assertEquals(2, json.get("returned").getAsInt());
        assertEquals(3, json.get("npc_count").getAsInt());
    }

    @Test
    void aBadLimitFallsBackToTheDefault() {
        JsonObject json = read(populated(), "mcp://entities?type=npcs&limit=abc");

        assertEquals(1, json.get("returned").getAsInt());
    }

    @Test
    void nullCollectionsAreSafe() {
        JsonObject json = read(entities(), "mcp://entities");

        assertEquals(0, json.get("returned").getAsInt());
        assertEquals(0, json.get("npc_count").getAsInt());
        assertTrue(json.getAsJsonArray("entities").isEmpty());
    }

    @Test
    void aPortalWithoutTargetMapIsStillListed() {
        EntitiesAPI api = entities();
        Portal portal = mock(Portal.class);
        when(portal.getTargetMap()).thenReturn(Optional.empty());
        doReturn(Collections.singletonList(portal)).when(api).getPortals();

        JsonObject json = read(api, "mcp://entities?type=portals");

        assertEquals(1, json.get("returned").getAsInt());
        assertFalse(json.getAsJsonArray("entities").get(0).getAsJsonObject().has("target_map_id"));
    }
}
