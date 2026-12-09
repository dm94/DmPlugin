package com.deeme.behaviours.urgentdetector;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.deeme.testutil.ReflectionSupport;
import com.github.manolo8.darkbot.core.objects.facades.DiminishQuestMediator;

import eu.darkbot.api.PluginAPI;
import eu.darkbot.api.managers.BotAPI;
import eu.darkbot.api.managers.ConfigAPI;
import eu.darkbot.shared.modules.TemporalModule;

/**
 * The urgent quest module itself lives in private.jar and is mocked as empty:
 * only the public detection and profile logic is tested.
 */
class UrgentDetectorTest {

    private UrgentDetector behaviour;
    private ConfigAPI configAPI;
    private BotAPI bot;
    private DiminishQuestMediator mediator;
    private UrgentDetectorConfig config;

    @BeforeEach
    void setUp() {
        behaviour = ReflectionSupport.newInstance(UrgentDetector.class);
        configAPI = mock(ConfigAPI.class);
        bot = mock(BotAPI.class);
        mediator = mock(DiminishQuestMediator.class);
        config = new UrgentDetectorConfig();
        config.timeToCheck = 0;

        ReflectionSupport.set(behaviour, "api", mock(PluginAPI.class));
        ReflectionSupport.set(behaviour, "configAPI", configAPI);
        ReflectionSupport.set(behaviour, "botApi", bot);
        ReflectionSupport.set(behaviour, "diminishQuestMediator", mediator);
        ReflectionSupport.set(behaviour, "config", config);
        ReflectionSupport.set(behaviour, "nextCheck", 0L);
    }

    @Test
    void doesNothingWhenNoUrgentQuestIsOpen() {
        behaviour.onTickBehavior();

        verify(configAPI, never()).setConfigProfile(any());
        verify(bot, never()).setModule(any());
    }

    @Test
    void waitsUntilTheNextCheckTime() {
        ReflectionSupport.set(behaviour, "nextCheck", System.currentTimeMillis() + 60000);

        behaviour.onTickBehavior();

        verify(mediator, never()).isWaitAccepting();
        verify(mediator, never()).isAccepted();
    }

    @Test
    void changesTheProfileWhenTheQuestIsAccepted() {
        when(mediator.isAccepted()).thenReturn(true);

        behaviour.onTickBehavior();

        verify(configAPI).setConfigProfile("config");
    }

    @Test
    void doesNotTakeTheQuestWhenThatOptionIsOff() {
        when(mediator.isWaitAccepting()).thenReturn(true);
        config.takeQuest = false;

        behaviour.onTickBehavior();

        verify(configAPI).setConfigProfile("config");
        verify(bot, never()).setModule(any());
    }

    @Test
    void neverReplacesATemporalModule() {
        when(mediator.isWaitAccepting()).thenReturn(true);
        TemporalModule temporal = mock(TemporalModule.class);
        when(bot.getModule()).thenReturn(temporal);

        behaviour.onTickBehavior();

        verify(bot, never()).setModule(any());
        verify(configAPI, never()).setConfigProfile(any());
    }

    @Test
    void theNextCheckIsPostponedAfterATick() {
        behaviour.onTickBehavior();

        assertTrue((Long) ReflectionSupport.get(behaviour, "nextCheck") > 0L);
    }

    @Test
    void setConfigStoresTheConfig() {
        @SuppressWarnings("unchecked")
        eu.darkbot.api.config.ConfigSetting<UrgentDetectorConfig> setting = mock(
                eu.darkbot.api.config.ConfigSetting.class);
        when(setting.getValue()).thenReturn(config);

        behaviour.setConfig(setting);

        org.junit.jupiter.api.Assertions.assertSame(config, ReflectionSupport.get(behaviour, "config"));
    }
}
