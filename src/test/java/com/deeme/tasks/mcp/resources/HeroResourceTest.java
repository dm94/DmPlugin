package com.deeme.tasks.mcp.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.game.other.GameMap;
import eu.darkbot.api.game.other.Health;
import eu.darkbot.api.game.other.Lockable;
import eu.darkbot.api.game.items.SelectableItem.Formation;
import eu.darkbot.api.managers.HeroAPI;
import eu.darkbot.api.managers.StarSystemAPI;

class HeroResourceTest {

    private static Health health() {
        Health health = mock(Health.class);
        when(health.getHp()).thenReturn(1000);
        when(health.getMaxHp()).thenReturn(2000);
        when(health.getHull()).thenReturn(500);
        when(health.getMaxHull()).thenReturn(1000);
        when(health.getShield()).thenReturn(300);
        when(health.getMaxShield()).thenReturn(600);
        when(health.hpPercent()).thenReturn(0.5);
        when(health.shieldPercent()).thenReturn(0.25);
        return health;
    }

    private static JsonObject read(HeroAPI hero, StarSystemAPI starSystem) {
        return JsonParser.parseString(new HeroResource(hero, starSystem).read("bot://hero"))
                .getAsJsonObject();
    }

    @Test
    void describesItself() {
        HeroResource resource = new HeroResource(mock(HeroAPI.class), mock(StarSystemAPI.class));

        assertEquals("bot://hero", resource.getUri());
        assertEquals("Hero Info", resource.getName());
        assertTrue(resource.getDescription().contains("health"));
        assertEquals("application/json", resource.getMimeType());
    }

    @Test
    void exposesHealthPositionAndMap() {
        HeroAPI hero = mock(HeroAPI.class);
        StarSystemAPI starSystem = mock(StarSystemAPI.class);
        GameMap map = mock(GameMap.class);
        when(map.getId()).thenReturn(42);
        when(map.getName()).thenReturn("5-2");

        when(hero.getId()).thenReturn(1);
        when(hero.getShipId()).thenReturn(2);
        Health health = health();
        when(hero.getHealth()).thenReturn(health);
        when(hero.getX()).thenReturn(1234.567);
        when(hero.getY()).thenReturn(-50.0);
        when(hero.getFormation()).thenReturn(Formation.CHEVRON);
        when(hero.hasPet()).thenReturn(true);
        when(starSystem.getCurrentMap()).thenReturn(map);

        JsonObject json = read(hero, starSystem);

        assertEquals(1, json.get("id").getAsInt());
        assertEquals(2, json.get("ship_id").getAsInt());
        assertEquals(50.0, json.getAsJsonObject("health").get("hp_percent").getAsDouble());
        assertEquals(25.0, json.getAsJsonObject("health").get("shield_percent").getAsDouble());
        assertEquals(1234.57, json.getAsJsonObject("position").get("x").getAsDouble());
        assertEquals("5-2", json.get("map_name").getAsString());
        assertEquals("CHEVRON", json.get("formation").getAsString());
        assertTrue(json.get("has_pet").getAsBoolean());
    }

    @Test
    void exposesAValidTarget() {
        HeroAPI hero = mock(HeroAPI.class);
        StarSystemAPI starSystem = mock(StarSystemAPI.class);
        Lockable target = mock(Lockable.class);
        when(target.isValid()).thenReturn(true);
        when(target.getId()).thenReturn(9);
        when(target.getX()).thenReturn(10.0);
        when(target.getY()).thenReturn(20.0);
        Health health = health();
        when(hero.getHealth()).thenReturn(health);
        when(hero.getLocalTarget()).thenReturn(target);

        JsonObject json = read(hero, starSystem);

        assertEquals(9, json.getAsJsonObject("target").get("id").getAsInt());
        assertEquals(10.0, json.getAsJsonObject("target").get("x").getAsDouble());
        assertFalse(json.has("map_id"));
    }

    @Test
    void anInvalidTargetIsOmitted() {
        HeroAPI hero = mock(HeroAPI.class);
        Lockable target = mock(Lockable.class);
        when(target.isValid()).thenReturn(false);
        Health health = health();
        when(hero.getHealth()).thenReturn(health);
        when(hero.getLocalTarget()).thenReturn(target);

        assertFalse(read(hero, mock(StarSystemAPI.class)).has("target"));
    }
}
