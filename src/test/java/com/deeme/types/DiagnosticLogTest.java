package com.deeme.types;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.util.concurrent.TimeUnit;

import com.github.manolo8.darkbot.Main;
import com.github.manolo8.darkbot.config.Config;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiagnosticLogTest {
    private Main previous;

    @BeforeEach
    void enableDeveloperMode() {
        previous = Main.INSTANCE;
        Main.INSTANCE = Mockito.mock(Main.class);
        Main.INSTANCE.config = Mockito.mock(Config.class);
        Main.INSTANCE.config.BOT_SETTINGS = Mockito.mock(Config.BotSettings.class);
        Main.INSTANCE.config.BOT_SETTINGS.OTHER = new Config.BotSettings.Other();
        Main.INSTANCE.config.BOT_SETTINGS.OTHER.DEV_STUFF = true;
    }

    @AfterEach
    void restoreMain() {
        Main.INSTANCE = previous;
    }

    @Test
    void suppressesErrorsAndRecoveriesWhenDeveloperModeIsOff() {
        PrintStream original = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes)) {
            System.setOut(output);
            DiagnosticLog.failure("Mode", "Check", "Timeout");
            Main.INSTANCE.config.BOT_SETTINGS.OTHER.DEV_STUFF = false;
            DiagnosticLog.recovered("Mode", "Check");
            DiagnosticLog.error("Mode", "Check", new IOException());
            Main.INSTANCE.config.BOT_SETTINGS.OTHER.DEV_STUFF = true;
            DiagnosticLog.recovered("Mode", "Check");
            DiagnosticLog.failure("Mode", "Check", "Timeout");
            Main.INSTANCE = null;
            DiagnosticLog.recovered("Mode", "Check");
            DiagnosticLog.failure("Mode", "Check", "Timeout");
        } finally {
            System.setOut(original);
        }
        assertEquals(2, bytes.toString().lines().count());
        assertTrue(bytes.toString().lines().allMatch(line -> line.endsWith("Timeout")));
    }

    @Test
    void limitsEachReasonAndReportsRecoveryOnceWithoutExposingExceptionText() {
        PrintStream original = System.out;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes)) {
            System.setOut(output);
            DiagnosticLog.failure("Test", "Refresh", "Timeout", 0);
            DiagnosticLog.failure("Test", "Refresh", "Unavailable", 1);
            DiagnosticLog.failure("Test", "Refresh", "Timeout", 2);
            DiagnosticLog.failure("Test", "Refresh", "Timeout", TimeUnit.MINUTES.toNanos(1));
            DiagnosticLog.recovered("Test", "Refresh");
            DiagnosticLog.recovered("Test", "Refresh");
            DiagnosticLog.error("Test", "Refresh", new IOException("https://private.test/?token=secret"));
            DiagnosticLog.recovered("Test", "Refresh");
        } finally {
            System.setOut(original);
        }
        String text = bytes.toString();
        assertEquals(6, text.lines().count());
        assertEquals(2, text.lines().filter(line -> line.endsWith("Timeout")).count());
        assertEquals(2, text.lines().filter(line -> line.endsWith("RECOVERED")).count());
        assertTrue(text.contains("[Test] Refresh | ERROR | IOException"));
        assertFalse(text.contains("private.test"));
        assertFalse(text.contains("secret"));
    }
}
