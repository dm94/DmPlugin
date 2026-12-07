package com.deeme.behaviours.sharedinfo;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Timer;
import javax.swing.WindowConstants;

import com.deemeplus.behaviors.sharedinfo.SharedEntity;
import com.deemeplus.behaviors.sharedinfo.SharedInfoConfig;

/**
 * Window that shows, once per second, every bot instance publishing to the
 * shared folder on this computer: its map, its server group and how many
 * entities it reports. It then lists the entities shared by the instances that
 * are on the same map and server as this one.
 */
final class SharedInfoWindow extends JFrame {
    private static final int MAX_LINES = 400;
    private static final int REFRESH_MILLIS = 1000;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final Font MONOSPACED = new Font(Font.MONOSPACED, Font.PLAIN, 12);

    private final SharedInfo behaviour;
    private final JTextArea text = new JTextArea(28, 96);

    private SharedInfoWindow(SharedInfo behaviour) {
        super("Shared Info [PLUS]");
        this.behaviour = behaviour;

        this.text.setEditable(false);
        this.text.setFont(MONOSPACED);

        add(new JScrollPane(this.text), BorderLayout.CENTER);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(860, 460));
        pack();
        setLocationRelativeTo(null);

        Timer timer = new Timer(REFRESH_MILLIS, e -> refresh());
        timer.setInitialDelay(0);
        timer.start();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                timer.stop();
            }
        });
    }

    static void open(SharedInfo behaviour) {
        SharedInfoWindow window = new SharedInfoWindow(behaviour);
        window.refresh();
        window.setVisible(true);
    }

    private void refresh() {
        try {
            List<SharedEntity> boxes = this.behaviour.getSharedBoxes();
            List<SharedEntity> npcs = this.behaviour.getSharedNpcs();
            List<SharedEntity> players = this.behaviour.getSharedPlayers();

            Map<String, Group> groups = new TreeMap<>();
            addAll(groups, boxes, "BOX");
            addAll(groups, npcs, "NPC");
            addAll(groups, players, "PLAYER");

            StringBuilder out = new StringBuilder();
            out.append("This instance: ").append(this.behaviour.instanceName())
                    .append("   |   map: ").append(this.behaviour.mapLabel())
                    .append("   |   server group: ").append(serverGroup())
                    .append("   |   sharing: ").append(this.behaviour.isEnabled() ? "ON" : "OFF")
                    .append('\n');
            out.append("Shared by the instances on this map: ").append(boxes.size()).append(" boxes, ")
                    .append(npcs.size()).append(" NPCs, ").append(players.size()).append(" players")
                    .append("   |   peers on this map: ").append(this.behaviour.getPeerCount())
                    .append('\n');
            out.append("Bus: ").append(LocalBusView.directory())
                    .append("   |   updated ").append(LocalTime.now().format(TIME_FORMAT))
                    .append("\n");
            out.append("Build: ").append(this.behaviour.buildAndSource()).append("\n\n");

            out.append("Instances publishing on this computer:\n");
            List<LocalBusView.BusInstance> instances = LocalBusView.read();
            if (instances.isEmpty()) {
                out.append("  none (the folder is empty)\n");
            }
            long now = System.currentTimeMillis();
            for (LocalBusView.BusInstance instance : instances) {
                out.append("  ").append(pad(instance.getName(), 24))
                        .append("map ").append(pad(instance.getMapName() + " (" + instance.getMapId() + ")", 12))
                        .append("group ").append(pad(orEmpty(instance.getServerGroup()), 8))
                        .append(instance.getEntityCount()).append(" entities   ")
                        .append(age(now - instance.getTimestamp())).append('\n');
            }

            out.append("\nEntities shared by the instances on the same map and server:\n");
            if (groups.isEmpty()) {
                out.append("  none right now: no other instance is on map ").append(this.behaviour.mapLabel())
                        .append(" with server group ").append(serverGroup())
                        .append(".\n");
            }

            int lines = 0;
            for (Map.Entry<String, Group> entry : groups.entrySet()) {
                Group group = entry.getValue();
                out.append("  [").append(entry.getKey()).append("]  ")
                        .append(group.boxes).append(" boxes, ")
                        .append(group.npcs).append(" NPCs, ")
                        .append(group.players).append(" players\n");

                for (String line : group.lines) {
                    if (lines++ >= MAX_LINES) {
                        out.append("  ...\n");
                        this.text.setText(out.toString());
                        this.text.setCaretPosition(0);
                        return;
                    }
                    out.append("    ").append(line).append('\n');
                }
            }

            this.text.setText(out.toString());
            this.text.setCaretPosition(0);
        } catch (RuntimeException ignored) {
            // The window only displays information; a failure must not affect the bot.
        }
    }

    private String serverGroup() {
        SharedInfoConfig config = this.behaviour.config();
        if (config == null) {
            return "?";
        }
        String group = config.serverGroup == null ? "" : config.serverGroup.trim();
        return group.isEmpty() ? "(empty = every instance)" : group;
    }

    private static void addAll(Map<String, Group> groups, List<SharedEntity> entities, String type) {
        for (SharedEntity entity : entities) {
            if (entity == null) {
                continue;
            }
            groups.computeIfAbsent(sourceOf(entity), key -> new Group()).add(type, describe(type, entity));
        }
    }

    private static String describe(String type, SharedEntity entity) {
        StringBuilder line = new StringBuilder();
        line.append(pad(type, 7)).append(pad(orEmpty(entity.getName()), 30))
                .append('(').append(Math.round(entity.getX())).append(", ")
                .append(Math.round(entity.getY())).append(')');

        String details = entity.getDetails();
        if (details != null && !details.isEmpty()) {
            line.append("  ").append(details);
        }
        return line.toString();
    }

    private static String sourceOf(SharedEntity entity) {
        String source = entity.getSource();
        return source == null || source.isEmpty() ? "Unknown instance" : source;
    }

    private static String age(long millis) {
        long seconds = Math.max(0L, millis / 1000L);
        return seconds + " s ago";
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String pad(String value, int width) {
        String text = value == null ? "" : value;
        StringBuilder padded = new StringBuilder(text);
        while (padded.length() < width) {
            padded.append(' ');
        }
        return padded.append(' ').toString();
    }

    private static final class Group {
        private final List<String> lines = new ArrayList<>();
        private int boxes;
        private int npcs;
        private int players;

        private void add(String type, String line) {
            if ("BOX".equals(type)) {
                this.boxes++;
            } else if ("NPC".equals(type)) {
                this.npcs++;
            } else {
                this.players++;
            }
            this.lines.add(line);
        }
    }
}
