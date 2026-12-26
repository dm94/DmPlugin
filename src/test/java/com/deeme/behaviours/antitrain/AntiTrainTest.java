package com.deeme.behaviours.antitrain;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.deeme.others.CustomSafety;
import com.deeme.testutil.ReflectionSupport;
import com.deeme.types.ConditionsManagement;

import eu.darkbot.api.game.entities.Player;
import eu.darkbot.api.game.other.EntityInfo;
import eu.darkbot.api.managers.HeroAPI;

class AntiTrainTest {

    private AntiTrain behaviour;
    private HeroAPI hero;
    private ConditionsManagement conditions;
    private CustomSafety safety;
    private AntiTrainConfig config;

    @BeforeEach
    void setUp() {
        behaviour = ReflectionSupport.newInstance(AntiTrain.class);
        hero = mock(HeroAPI.class);
        conditions = mock(ConditionsManagement.class);
        safety = mock(CustomSafety.class);
        config = new AntiTrainConfig();
        config.normalCondition = null;

        ReflectionSupport.set(behaviour, "hero", hero);
        ReflectionSupport.set(behaviour, "conditionsManagement", conditions);
        ReflectionSupport.set(behaviour, "customSafety", safety);
        ReflectionSupport.set(behaviour, "config", config);
    }

    private static Player enemy(double distance) {
        Player player = mock(Player.class);
        EntityInfo info = mock(EntityInfo.class);
        when(info.isEnemy()).thenReturn(true);
        when(player.getEntityInfo()).thenReturn(info);
        when(player.isBlacklisted()).thenReturn(false);
        when(player.distanceTo(any())).thenReturn(distance);
        return player;
    }

    @Test
    void withoutConfigItDoesNothing() {
        ReflectionSupport.set(behaviour, "config", null);

        behaviour.onTickBehavior();

        verifyNoInteractions(conditions);
    }

    @Test
    void aZeroEnemyLimitDisablesIt() {
        config.maxEnemies = 0;
        ReflectionSupport.set(behaviour, "players",
                Collections.singletonList(enemy(100.0)));

        behaviour.onTickBehavior();

        verifyNoInteractions(conditions);
    }

    @Test
    void anEmptyPlayerListMeansNoEnemies() {
        ReflectionSupport.set(behaviour, "players", Collections.emptyList());

        behaviour.onTickBehavior();

        verify(safety, never()).escapeTick();
        verifyNoInteractions(conditions);
    }

    @Test
    void escapesWhenTheEnemyLimitIsReached() {
        ReflectionSupport.set(behaviour, "players", Arrays.asList(enemy(100.0), enemy(200.0)));
        config.maxEnemies = 2;
        config.run = true;

        behaviour.onTickBehavior();

        verify(safety).escapeTick();
        verify(conditions).useKeyWithConditions(config.selectable1);
        verify(conditions).useKeyWithConditions(config.selectable5);
    }

    @Test
    void doesNotEscapeButStillUsesItemsWhenRunIsOff() {
        ReflectionSupport.set(behaviour, "players", Arrays.asList(enemy(100.0), enemy(200.0)));
        config.maxEnemies = 2;
        config.run = false;

        behaviour.onTickBehavior();

        verify(safety, never()).escapeTick();
        verify(conditions).useKeyWithConditions(config.selectable1);
    }

    @Test
    void distantEnemiesAreNotCounted() {
        ReflectionSupport.set(behaviour, "players", Collections.singletonList(enemy(5000.0)));
        config.maxEnemies = 1;
        config.ignoreDistance = 1500;

        behaviour.onTickBehavior();

        verify(safety, never()).escapeTick();
    }

    @Test
    void aBlacklistedPlayerCountsAsAnEnemy() {
        Player player = mock(Player.class);
        EntityInfo info = mock(EntityInfo.class);
        when(info.isEnemy()).thenReturn(false);
        when(player.getEntityInfo()).thenReturn(info);
        when(player.isBlacklisted()).thenReturn(true);
        when(player.distanceTo(any())).thenReturn(100.0);
        ReflectionSupport.set(behaviour, "players", Collections.singletonList(player));
        config.maxEnemies = 1;

        behaviour.onTickBehavior();

        verify(safety).escapeTick();
    }

    @Test
    void aFriendlyPlayerIsNotAnEnemy() {
        Player player = mock(Player.class);
        EntityInfo info = mock(EntityInfo.class);
        when(info.isEnemy()).thenReturn(false);
        when(player.getEntityInfo()).thenReturn(info);
        when(player.distanceTo(any())).thenReturn(100.0);
        ReflectionSupport.set(behaviour, "players", Collections.singletonList(player));
        config.maxEnemies = 1;

        behaviour.onTickBehavior();

        verify(safety, never()).escapeTick();
    }
}
