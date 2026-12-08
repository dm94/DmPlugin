package com.deeme.behaviours.autocloack;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.deeme.testutil.ReflectionSupport;
import com.deeme.types.ConditionsManagement;

import eu.darkbot.api.config.types.Condition;
import eu.darkbot.api.game.items.SelectableItem.Cpu;
import eu.darkbot.api.game.other.GameMap;
import eu.darkbot.api.managers.HeroAPI;

class AutoCloackTest {

    private AutoCloack behaviour;
    private HeroAPI hero;
    private ConditionsManagement conditions;
    private AutoCloackConfig config;
    private Condition condition;

    @BeforeEach
    void setUp() {
        behaviour = ReflectionSupport.newInstance(AutoCloack.class);
        hero = mock(HeroAPI.class);
        conditions = mock(ConditionsManagement.class);
        condition = mock(Condition.class);
        config = new AutoCloackConfig();
        config.autoCloakShip = true;
        config.secondsOfWaiting = 0;
        config.onlyPvpMaps = false;
        config.condition = condition;

        ReflectionSupport.set(behaviour, "heroApi", hero);
        ReflectionSupport.set(behaviour, "conditionsManagement", conditions);
        ReflectionSupport.set(behaviour, "config", config);
        ReflectionSupport.set(behaviour, "lastTimeAttack", 0L);
        ReflectionSupport.set(behaviour, "nextCloakAttempt", 0L);
    }

    @Test
    void withoutConfigItDoesNothing() {
        ReflectionSupport.set(behaviour, "config", null);

        behaviour.onTickBehavior();

        verify(conditions, never()).useKeyWithConditions(any(Condition.class), any());
    }

    @Test
    void cloaksWhenIdle() {
        behaviour.onTickBehavior();

        verify(conditions).useKeyWithConditions(condition, Cpu.CL04K);
    }

    @Test
    void waitsBetweenAttempts() {
        behaviour.onTickBehavior();
        behaviour.onTickBehavior();

        verify(conditions, times(1)).useKeyWithConditions(condition, Cpu.CL04K);
    }

    @Test
    void doesNotCloakWhileAttacking() {
        when(hero.isAttacking()).thenReturn(true);

        behaviour.onTickBehavior();

        verify(conditions, never()).useKeyWithConditions(any(Condition.class), any());
    }

    @Test
    void doesNotCloakWhenAlreadyInvisible() {
        when(hero.isInvisible()).thenReturn(true);

        behaviour.onTickBehavior();

        verify(conditions, never()).useKeyWithConditions(any(Condition.class), any());
    }

    @Test
    void doesNotCloakBeforeTheWaitingTimeEnds() {
        config.secondsOfWaiting = 600;
        ReflectionSupport.set(behaviour, "lastTimeAttack", System.currentTimeMillis());

        behaviour.onTickBehavior();

        verify(conditions, never()).useKeyWithConditions(any(Condition.class), any());
    }

    @Test
    void doesNotCloakOnPvpMapsWhenThatOptionIsOn() {
        config.onlyPvpMaps = true;
        GameMap map = mock(GameMap.class);
        when(map.isPvp()).thenReturn(true);
        when(hero.getMap()).thenReturn(map);

        behaviour.onTickBehavior();

        verify(conditions, never()).useKeyWithConditions(any(Condition.class), any());
    }

    @Test
    void cloaksOnAPeacefulMapWhenOnlyPvpIsOn() {
        config.onlyPvpMaps = true;
        GameMap map = mock(GameMap.class);
        when(map.isPvp()).thenReturn(false);
        when(hero.getMap()).thenReturn(map);

        behaviour.onTickBehavior();

        verify(conditions).useKeyWithConditions(condition, Cpu.CL04K);
    }

    @Test
    @SuppressWarnings("unchecked")
    void setConfigStoresTheConfigAndResetsTheTimer() {
        eu.darkbot.api.config.ConfigSetting<AutoCloackConfig> setting = mock(
                eu.darkbot.api.config.ConfigSetting.class);
        when(setting.getValue()).thenReturn(config);
        ReflectionSupport.set(behaviour, "lastTimeAttack", 1L);

        behaviour.setConfig(setting);

        org.junit.jupiter.api.Assertions.assertSame(config, ReflectionSupport.get(behaviour, "config"));
        assertTrue((Long) ReflectionSupport.get(behaviour, "lastTimeAttack") > 1L);
    }
}
