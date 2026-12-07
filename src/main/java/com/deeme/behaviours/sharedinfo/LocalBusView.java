package com.deeme.behaviours.sharedinfo;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Read-only view of the folder where every bot instance on this computer
 * publishes what it sees. It is only used to show the user that the instances
 * are publishing, on which map and with how many entities, including the ones
 * that are not on the same map and therefore are not shared.
 */
final class LocalBusView {
    private static final String DIRECTORY_NAME = "dmpluginplus-shared-info";
    private static final String FILE_PREFIX = "instance-";
    private static final String FILE_SUFFIX = ".json";

    private static String lastError = "";

    private LocalBusView() {
    }

    static Path directory() {
        return Paths.get(System.getProperty("java.io.tmpdir", "."), DIRECTORY_NAME);
    }

    static List<BusInstance> read() {
        Path directory = directory();
        if (!Files.isDirectory(directory)) {
            return Collections.emptyList();
        }

        List<BusInstance> instances = new ArrayList<>();
        try (DirectoryStream<Path> files = Files.newDirectoryStream(directory, FILE_PREFIX + "*" + FILE_SUFFIX)) {
            for (Path file : files) {
                BusInstance instance = read(file);
                if (instance != null) {
                    instances.add(instance);
                }
            }
        } catch (IOException error) {
            logError("listing " + directory, error);
            return Collections.emptyList();
        }

        Collections.sort(instances, (first, second) -> first.name.compareToIgnoreCase(second.name));
        return instances;
    }

    private static BusInstance read(Path file) {
        try {
            String json = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            BusInstance instance = new BusInstance();
            instance.id = stringField(json, "instanceId");
            instance.name = stringField(json, "instanceName");
            instance.serverGroup = stringField(json, "serverGroup");
            instance.mapName = stringField(json, "mapName");
            instance.mapId = (int) longField(json, "mapId");
            instance.timestamp = longField(json, "timestamp");
            instance.entityCount = count(json, "\"type\":\"");
            return instance;
        } catch (IOException | RuntimeException error) {
            logError("reading " + file, error);
            return null;
        }
    }

    private static void logError(String context, Throwable error) {
        String key = context + ": " + error;
        if (key.equals(lastError)) {
            return;
        }
        lastError = key;

        StringWriter trace = new StringWriter();
        error.printStackTrace(new PrintWriter(trace));

        System.out.println("[Shared Info] ERROR reading the shared bus | " + context + " | "
                + error.getClass().getName() + ": " + error.getMessage());
        System.out.println(trace);
    }

    private static String stringField(String json, String key) {
        String marker = "\"" + key + "\":\"";
        int start = json.indexOf(marker);
        if (start < 0) {
            return "";
        }

        start += marker.length();
        StringBuilder value = new StringBuilder();
        for (int i = start; i < json.length(); i++) {
            char current = json.charAt(i);
            if (current == '\\' && i + 1 < json.length()) {
                char escaped = json.charAt(++i);
                if (escaped == 'u' && i + 4 < json.length()) {
                    value.append((char) Integer.parseInt(json.substring(i + 1, i + 5), 16));
                    i += 4;
                } else if (escaped == 'n') {
                    value.append('\n');
                } else {
                    value.append(escaped);
                }
            } else if (current == '"') {
                break;
            } else {
                value.append(current);
            }
        }
        return value.toString();
    }

    private static long longField(String json, String key) {
        String marker = "\"" + key + "\":";
        int start = json.indexOf(marker);
        if (start < 0) {
            return 0L;
        }

        start += marker.length();
        int end = start;
        if (end < json.length() && json.charAt(end) == '-') {
            end++;
        }
        while (end < json.length() && Character.isDigit(json.charAt(end))) {
            end++;
        }
        if (end == start) {
            return 0L;
        }
        try {
            return Long.parseLong(json.substring(start, end));
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    private static int count(String json, String token) {
        int count = 0;
        int index = json.indexOf(token);
        while (index >= 0) {
            count++;
            index = json.indexOf(token, index + token.length());
        }
        return count;
    }

    static final class BusInstance {
        private String id = "";
        private String name = "";
        private String serverGroup = "";
        private String mapName = "";
        private int mapId;
        private long timestamp;
        private int entityCount;

        String getId() {
            return this.id;
        }

        String getName() {
            return this.name;
        }

        String getServerGroup() {
            return this.serverGroup;
        }

        String getMapName() {
            return this.mapName;
        }

        int getMapId() {
            return this.mapId;
        }

        long getTimestamp() {
            return this.timestamp;
        }

        int getEntityCount() {
            return this.entityCount;
        }

        String describe() {
            String group = this.serverGroup == null || this.serverGroup.isEmpty() ? "(empty)" : this.serverGroup;
            return this.name + "=" + this.mapName + "(" + this.mapId + ")/" + group + "/" + this.entityCount + " entities";
        }
    }
}
