package com.deeme.tasks.mcp.modules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.deeme.testutil.ReflectionSupport;

import eu.darkbot.api.config.ConfigSetting;
import eu.darkbot.api.game.entities.Npc;
import eu.darkbot.api.game.other.Locatable;
import eu.darkbot.api.game.other.Location;
import eu.darkbot.api.managers.AttackAPI;
import eu.darkbot.api.managers.EntitiesAPI;
import eu.darkbot.api.managers.HeroAPI;
import eu.darkbot.api.managers.MovementAPI;

class TargetKillerModuleTest {

    private TargetKillerModule module;
    private HeroAPI hero;
    private AttackAPI attack;
    private EntitiesAPI entities;
    private MovementAPI movement;
    private ConfigSetting<Integer> maxCircleIterations;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        module = ReflectionSupport.newInstance(TargetKillerModule.class);
        hero = mock(HeroAPI.class);
        attack = mock(AttackAPI.class);
        entities = mock(EntitiesAPI.class);
        movement = mock(MovementAPI.class);
        maxCircleIterations = mock(ConfigSetting.class);

        ReflectionSupport.set(module, "hero", hero);
        ReflectionSupport.set(module, "attack", attack);
        ReflectionSupport.set(module, "entities", entities);
        ReflectionSupport.set(module, "movement", movement);
        ReflectionSupport.set(module, "maxCircleIterations", maxCircleIterations);
        ReflectionSupport.set(module, "targetId", 77);
        ReflectionSupport.set(module, "deadlineMs", 0L);
        ReflectionSupport.set(module, "lastSeenMs", 0L);
        ReflectionSupport.set(module, "done", false);
        ReflectionSupport.set(module, "target", null);

        doReturn(Collections.emptyList()).when(entities).getNpcs();
        doReturn(Collections.emptyList()).when(entities).getPlayers();
        doReturn(Collections.emptyList()).when(entities).getPets();
        when(maxCircleIterations.getValue()).thenReturn(1);
    }

    private Npc npc(int id) {
        Npc npc = mock(Npc.class);
        when(npc.getId()).thenReturn(id);
        when(npc.isValid()).thenReturn(true);
        eu.darkbot.api.config.types.NpcInfo info = mock(eu.darkbot.api.config.types.NpcInfo.class);
        when(info.getRadius()).thenReturn(500.0);
        when(npc.getInfo()).thenReturn(info);
        return npc;
    }

    @Test
    void reportsItsTargetUntilItIsDone() {
        assertEquals("MCP Hunter | target 77", module.getStatus());
        assertEquals("MCP Hunter | target 77", module.getStoppedStatus());

        ReflectionSupport.set(module, "done", true);

        assertEquals("MCP Hunter | returning", module.getStatus());
    }

    @Test
    void aFinishedHunterDoesNothing() {
        ReflectionSupport.set(module, "done", true);

        module.onTickModule();

        verify(hero, never()).setLocalTarget(any());
        verify(attack, never()).tryLockAndAttack();
    }

    @Test
    void anAbsentTargetEndsTheTickWithoutActions() {
        module.onTickModule();

        verify(hero, never()).setLocalTarget(any());
        verify(movement, never()).moveTo(any(Locatable.class));
    }

    @Test
    void findsAndAttacksAnNpcById() {
        Npc npc = npc(77);
        doReturn(Collections.singletonList(npc)).when(entities).getNpcs();

        Location destination = mock(Location.class);
        Location targetLocation = mock(Location.class);
        when(movement.getDestination()).thenReturn(destination);
        when(npc.getLocationInfo()).thenReturn(mock(eu.darkbot.api.game.other.LocationInfo.class));
        when(npc.getLocationInfo().destinationInTime(400)).thenReturn(targetLocation);
        when(hero.distanceTo(any(Locatable.class))).thenReturn(100.0);
        when(targetLocation.angleTo(any(Locatable.class))).thenReturn(0.0);
        when(attack.modifyRadius(anyDouble())).thenReturn(500.0);
        when(attack.hasTarget()).thenReturn(true);
        when(attack.getTarget()).thenReturn(npc);
        when(movement.canMove(any(Locatable.class))).thenReturn(true);

        module.onTickModule();

        verify(hero).setLocalTarget(npc);
        verify(attack).setTarget(npc);
        verify(attack).tryLockAndAttack();
        verify(movement).moveTo(any(Locatable.class));
        assertSame(npc, ReflectionSupport.get(module, "target"));
    }

    @Test
    void aValidTargetIsReused() {
        Npc npc = npc(9);
        ReflectionSupport.set(module, "target", npc);
        // The stored target is valid, so no lookup in the entity lists is needed.
        module.onTickModule();

        verify(hero).setLocalTarget(npc);
        verify(entities, never()).getPlayers();
    }

    @Test
    void anInvalidTargetIsNotAttacked() {
        Npc npc = mock(Npc.class);
        when(npc.isValid()).thenReturn(false);
        when(npc.getLocationInfo()).thenReturn(mock(eu.darkbot.api.game.other.LocationInfo.class));
        ReflectionSupport.set(module, "target", npc);

        module.onTickModule();

        verify(hero, never()).setLocalTarget(any());
        verify(attack, never()).tryLockAndAttack();
        assertSame(npc, ReflectionSupport.get(module, "target"));
    }

    @Test
    void aTargetInAPetListIsAlsoFound() {
        eu.darkbot.api.game.entities.Pet pet = mock(eu.darkbot.api.game.entities.Pet.class);
        when(pet.getId()).thenReturn(77);
        doReturn(Collections.singletonList(pet)).when(entities).getPets();

        module.onTickModule();

        verify(hero).setLocalTarget(pet);
    }

    @Test
    void stoppingAFinishedHunterIsANoop() {
        ReflectionSupport.set(module, "done", true);

        module.stop();

        assertTrueDone();
        verify(attack, never()).setTarget(null);
    }

    private void assertTrueDone() {
        assertTrue((Boolean) ReflectionSupport.get(module, "done"));
    }
}
