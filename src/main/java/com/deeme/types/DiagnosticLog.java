package com.deeme.types;

import com.github.manolo8.darkbot.Main;
import com.github.manolo8.darkbot.config.Config;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public final class DiagnosticLog {
    private static final long INTERVAL = TimeUnit.MINUTES.toNanos(1);
    private static final Map<String, Map<String, Long>> failures = new HashMap<>();

    private DiagnosticLog() {
    }

    private static boolean developerMode() {
        Main main = Main.INSTANCE;
        Config config = main == null ? null : main.config;
        if (config == null || config.BOT_SETTINGS == null || config.BOT_SETTINGS.OTHER == null
                || !config.BOT_SETTINGS.OTHER.DEV_STUFF) {
            failures.clear();
            return false;
        }
        return true;
    }

    public static void error(String module, String operation, Throwable error) {
        failure(module, operation, error.getClass().getSimpleName());
    }

    public static void failure(String module, String operation, String reason) {
        failure(module, operation, reason, System.nanoTime());
    }

    static synchronized void failure(String module, String operation, String reason, long now) {
        if (!developerMode()) {
            return;
        }
        String key = "[" + module + "] " + operation;
        Map<String, Long> reasons = failures.computeIfAbsent(key, ignored -> new HashMap<>());
        Long last = reasons.get(reason);
        if (last == null || now - last >= INTERVAL) {
            reasons.put(reason, now);
            System.out.println(key + " | ERROR | " + reason);
        }
    }

    public static synchronized void recovered(String module, String operation) {
        if (!failures.isEmpty() && developerMode()) {
            String key = "[" + module + "] " + operation;
            if (failures.remove(key) != null) {
                System.out.println(key + " | RECOVERED");
            }
        }
    }
}
