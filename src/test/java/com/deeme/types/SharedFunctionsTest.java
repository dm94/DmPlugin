package com.deeme.types;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import eu.darkbot.api.PluginAPI;
import eu.darkbot.api.game.entities.Ship;
import eu.darkbot.api.game.other.EntityInfo;
import eu.darkbot.api.game.other.Locatable;
import eu.darkbot.api.game.other.LocationInfo;
import eu.darkbot.api.managers.EntitiesAPI;
import eu.darkbot.api.managers.HeroAPI;

class SharedFunctionsTest {

    private static Ship ship(int id, boolean valid, boolean enemy, boolean attacking, double distance) {
        Ship ship = mock(Ship.class);
        when(ship.getId()).thenReturn(id);
        when(ship.isValid()).thenReturn(valid);

        EntityInfo info = mock(EntityInfo.class);
        when(info.isEnemy()).thenReturn(enemy);
        when(ship.getEntityInfo()).thenReturn(info);

        LocationInfo location = mock(LocationInfo.class);
        when(location.distanceTo(org.mockito.ArgumentMatchers.any(Locatable.class))).thenReturn(distance);
        when(ship.getLocationInfo()).thenReturn(location);

        return ship;
    }

    private static HeroAPI hero() {
        HeroAPI hero = mock(HeroAPI.class);
        when(hero.getId()).thenReturn(1);
        return hero;
    }

    @Test
    void returnsNullForMissingOrEmptyCollections() {
        HeroAPI hero = hero();
        Ship assaulted = ship(2, true, true, true, 1);

        assertNull(SharedFunctions.getAttacker(assaulted, (List<Ship>) null, hero));
        assertNull(SharedFunctions.getAttacker(assaulted, Collections.emptyList(), hero));
    }

    @Test
    void findsTheNearestEnemyAttackingTheShip() {
        HeroAPI hero = hero();
        Ship assaulted = ship(2, true, true, true, 1);

        Ship far = ship(10, true, true, true, 20);
        Ship near = ship(11, true, true, true, 5);
        when(far.isAttacking(assaulted)).thenReturn(true);
        when(near.isAttacking(assaulted)).thenReturn(true);

        assertSame(near, SharedFunctions.getAttacker(assaulted, Arrays.asList(far, near), hero));
    }

    @Test
    void skipsTheHeroInvalidShipsAndShipsThatAreNotAttacking() {
        HeroAPI hero = hero();
        Ship assaulted = ship(2, true, true, true, 1);

        Ship self = ship(1, true, true, true, 1);
        Ship invalid = ship(20, false, true, true, 1);
        Ship idle = ship(21, true, true, true, 1);
        Ship attacker = ship(22, true, true, true, 9);
        when(self.isAttacking(assaulted)).thenReturn(true);
        when(invalid.isAttacking(assaulted)).thenReturn(true);
        when(idle.isAttacking(assaulted)).thenReturn(false);
        when(attacker.isAttacking(assaulted)).thenReturn(true);

        assertSame(attacker,
                SharedFunctions.getAttacker(assaulted, Arrays.asList(self, invalid, idle, attacker), hero));
    }

    @Test
    void byDefaultIgnoresShipsThatAreNotEnemies() {
        HeroAPI hero = hero();
        Ship assaulted = ship(2, true, true, true, 1);

        Ship friendly = ship(30, true, false, true, 1);
        when(friendly.isAttacking(assaulted)).thenReturn(true);

        assertNull(SharedFunctions.getAttacker(assaulted, Collections.singletonList(friendly), hero));
    }

    @Test
    void canIncludeShipsThatAreNotEnemies() {
        HeroAPI hero = hero();
        Ship assaulted = ship(2, true, true, true, 1);

        Ship friendly = ship(30, true, false, true, 1);
        when(friendly.isAttacking(assaulted)).thenReturn(true);

        assertSame(friendly,
                SharedFunctions.getAttacker(assaulted, Collections.singletonList(friendly), hero, false));
    }

    @Test
    void findsTheAttackerUsingThePluginApi() {
        HeroAPI hero = hero();
        Ship assaulted = ship(2, true, true, true, 1);
        Ship attacker = ship(40, true, true, true, 3);
        when(attacker.isAttacking(assaulted)).thenReturn(true);

        EntitiesAPI entities = mock(EntitiesAPI.class);
        doReturn(new ArrayList<>(Collections.singletonList(attacker))).when(entities).getShips();

        PluginAPI api = mock(PluginAPI.class);
        when(api.getAPI(HeroAPI.class)).thenReturn(hero);
        when(api.getAPI(EntitiesAPI.class)).thenReturn(entities);

        assertSame(attacker, SharedFunctions.getAttacker(assaulted, api));
        assertTrue(SharedFunctions.hasAttacker(assaulted, api));
    }

    @Test
    void hasAttackerIsFalseWithoutAttackers() {
        HeroAPI hero = hero();
        Ship assaulted = ship(2, true, true, true, 1);

        EntitiesAPI entities = mock(EntitiesAPI.class);
        when(entities.getShips()).thenReturn(new ArrayList<>());

        PluginAPI api = mock(PluginAPI.class);
        when(api.getAPI(HeroAPI.class)).thenReturn(hero);
        when(api.getAPI(EntitiesAPI.class)).thenReturn(entities);

        assertFalse(SharedFunctions.hasAttacker(assaulted, api));
    }
}
