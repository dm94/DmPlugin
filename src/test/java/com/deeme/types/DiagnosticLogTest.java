package com.deeme.types;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiagnosticLogTest {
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
