package com.deeme.behaviours;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.deeme.testutil.ReflectionSupport;
import com.deeme.types.ConditionsManagement;
import com.deeme.types.config.CustomEventsConfig;

class CustomEventsTest {

    private CustomEvents behaviour;
    private ConditionsManagement conditions;
    private CustomEventsConfig config;

    @BeforeEach
    void setUp() {
        behaviour = ReflectionSupport.newInstance(CustomEvents.class);
        conditions = mock(ConditionsManagement.class);
        config = new CustomEventsConfig();
        ReflectionSupport.set(behaviour, "conditionsManagement", conditions);
        ReflectionSupport.set(behaviour, "config", config);
    }

    @Test
    void ticksEveryConfiguredEvent() {
        behaviour.onTickBehavior();

        verify(conditions).useKeyWithConditions(config.otherKey);
        verify(conditions).useKeyWithConditions(config.otherKey5);
        verify(conditions).useKeyWithConditions(config.selectable1);
        verify(conditions).useKeyWithConditions(config.selectable10);
        verify(conditions, times(5)).useKeyWithConditions(any(com.deeme.types.config.ExtraKeyConditionsKey.class));
        verify(conditions, times(10))
                .useKeyWithConditions(any(com.deeme.types.config.ExtraKeyConditionsSelectable.class));
    }

    @Test
    void stoppedTicksOnlyWhenConfigured() {
        behaviour.onStoppedBehavior();

        verify(conditions, never()).useKeyWithConditions(any(com.deeme.types.config.ExtraKeyConditionsKey.class));

        config.tickStopped = true;
        behaviour.onStoppedBehavior();

        verify(conditions).useKeyWithConditions(config.otherKey);
    }

    @Test
    @SuppressWarnings("unchecked")
    void setConfigReplacesTheConfig() {
        CustomEventsConfig other = new CustomEventsConfig();
        other.tickStopped = true;
        eu.darkbot.api.config.ConfigSetting<CustomEventsConfig> setting = mock(
                eu.darkbot.api.config.ConfigSetting.class);
        org.mockito.Mockito.when(setting.getValue()).thenReturn(other);

        behaviour.setConfig(setting);

        assertEquals(other, ReflectionSupport.get(behaviour, "config"));
    }
}
