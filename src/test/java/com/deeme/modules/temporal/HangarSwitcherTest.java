package com.deeme.modules.temporal;

import com.github.manolo8.darkbot.backpage.HangarManager;
import eu.darkbot.api.PluginAPI;
import eu.darkbot.api.game.other.Gui;
import eu.darkbot.api.managers.BotAPI;
import eu.darkbot.api.managers.GameScreenAPI;
import eu.darkbot.api.managers.PetAPI;
import eu.darkbot.shared.utils.SafetyFinder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class HangarSwitcherTest {
    private final SafetyFinder safety = mock(SafetyFinder.class);
    private final HangarManager hangars = mock(HangarManager.class);
    private final Gui disconnected = mock(Gui.class);
    private HangarSwitcher switcher;

    @BeforeEach
    void setUp() {
        PluginAPI api = mock(PluginAPI.class);
        GameScreenAPI screen = mock(GameScreenAPI.class);
        when(api.requireAPI(GameScreenAPI.class)).thenReturn(screen);
        when(api.requireAPI(PetAPI.class)).thenReturn(mock(PetAPI.class));
        when(api.requireInstance(SafetyFinder.class)).thenReturn(safety);
        when(screen.getGui("lost_connection")).thenReturn(disconnected);
        switcher = new HangarSwitcher(hangars, api, mock(BotAPI.class), 2);
    }

    @Test
    void waitsForSafetyBeforeLoadingHangars() throws Exception {
        when(safety.tick()).thenReturn(false, true);
        switcher.onTickModule();
        verifyNoInteractions(hangars);
        switcher.onTickModule();
        verify(hangars).updateHangarList();
    }

    @Test
    void skipsSafetyOnceDisconnected() throws Exception {
        when(disconnected.isVisible()).thenReturn(true);
        switcher.onTickStopped();
        verifyNoInteractions(safety);
        verify(hangars).updateHangarList();
    }
}
