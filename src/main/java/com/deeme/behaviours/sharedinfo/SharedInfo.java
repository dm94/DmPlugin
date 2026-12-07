package com.deeme.behaviours.sharedinfo;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.swing.JComponent;

import com.deeme.types.VerifierChecker;
import com.deeme.types.backpage.Utils;
import com.deemeplus.behaviors.sharedinfo.SharedInfoBehaviour;
import com.deemeplus.behaviors.sharedinfo.SharedInfoConfig;

import eu.darkbot.api.PluginAPI;
import eu.darkbot.api.config.ConfigSetting;
import eu.darkbot.api.extensions.ExtraMenus;
import eu.darkbot.api.extensions.Feature;
import eu.darkbot.api.extensions.FeatureInfo;
import eu.darkbot.api.extensions.PluginInfo;
import eu.darkbot.api.game.entities.Box;
import eu.darkbot.api.game.entities.Npc;
import eu.darkbot.api.game.entities.Player;
import eu.darkbot.api.game.other.GameMap;
import eu.darkbot.api.managers.AuthAPI;
import eu.darkbot.api.managers.EntitiesAPI;
import eu.darkbot.api.managers.ExtensionsAPI;
import eu.darkbot.api.managers.HeroAPI;
import eu.darkbot.api.managers.I18nAPI;

@Feature(name = "Shared Info [PLUS]", description = "Shares the boxes, NPCs and players seen by each bot with the other bot instances running on the same computer")
public class SharedInfo extends SharedInfoBehaviour implements ExtraMenus {
    /**
     * Build marker written to the bot log when the feature starts, so it is
     * possible to tell at a glance which version of the code is loaded.
     */
    static final String BUILD = "shared-info-2026-12-07.4";

    private static final long STARTUP_RETRY_MILLIS = 10000L;

    private final I18nAPI i18n;
    private final HeroAPI hero;
    private final EntitiesAPI entities;
    private final FeatureInfo<?> featureInfo;

    private ConfigSetting<SharedInfoConfig> configSetting;
    private String loadedFrom = "unknown";
    private String loadedHash = "unknown";
    private boolean startupLogged = false;
    private long nextStartupAttempt = 0L;
    private long nextCycle = 0L;
    private Map<String, Integer> lastPeerCounts = new HashMap<>();
    private String lastError = "";

    public SharedInfo(PluginAPI api) throws SecurityException {
        super(api);

        if (!Arrays.equals(VerifierChecker.class.getSigners(), getClass().getSigners())) {
            throw new SecurityException();
        }

        AuthAPI auth = api.requireAPI(AuthAPI.class);

        VerifierChecker.requireAuthenticity(auth);

        ExtensionsAPI extensionsAPI = api.requireAPI(ExtensionsAPI.class);
        this.featureInfo = extensionsAPI.getFeatureInfo(this.getClass());
        Utils.discordDonorCheck(this.featureInfo, auth.getAuthId());

        this.i18n = api.requireAPI(I18nAPI.class);
        this.hero = api.requireAPI(HeroAPI.class);
        this.entities = api.requireAPI(EntitiesAPI.class);
    }

    @Override
    public void setConfig(ConfigSetting<SharedInfoConfig> setting) {
        super.setConfig(setting);
        this.configSetting = setting;
    }

    @Override
    public void onTickBehavior() {
        super.onTickBehavior();

        try {
            long now = System.currentTimeMillis();
            logStartup(now);
            logCycle(now);
        } catch (RuntimeException error) {
            logError("tracing the shared information", error);
        }
    }

    @Override
    public boolean autoSubmenu() {
        return false;
    }

    @Override
    public Collection<JComponent> getExtraMenuItems(PluginAPI api) {
        PluginInfo pluginInfo = this.featureInfo == null ? null : this.featureInfo.getPluginInfo();
        String label = this.i18n.getOrDefault(pluginInfo, "shared_info.menu_show", "Show shared info");

        return Collections.singletonList(create(label, e -> SharedInfoWindow.open(this)));
    }

    /**
     * Writes once which build, jar and bus folder this instance is using. The
     * jar hash can be compared with the delivered jar to know whether the
     * running classes are the expected ones.
     */
    private void logStartup(long now) {
        if (this.startupLogged || now < this.nextStartupAttempt) {
            return;
        }
        this.nextStartupAttempt = now + STARTUP_RETRY_MILLIS;

        Path jar = codeSource();
        if (jar != null) {
            this.loadedFrom = jar.toString();
            this.loadedHash = sha256(jar);
        }

        Path bus = LocalBusView.directory();
        boolean exists = Files.isDirectory(bus);
        boolean writable = Files.isWritable(bus);
        if (!exists) {
            Path parent = bus.getParent();
            writable = parent != null && Files.isWritable(parent);
        }
        int files = LocalBusView.read().size();

        System.out.println("[Shared Info] build: " + BUILD
                + " | loaded from: " + this.loadedFrom
                + " | jar sha256: " + this.loadedHash
                + " | bus: " + bus
                + " (exists: " + exists + ", writable: " + writable + ", files: " + files + ")");
        this.startupLogged = true;
    }

    /**
     * One line per update cycle with what this instance publishes, which other
     * instances are on the same map and server, and how many entities were
     * merged from them. A separate line is written whenever a peer appears,
     * disappears or changes the number of entities it reports.
     */
    private void logCycle(long now) {
        SharedInfoConfig config = config();
        int interval = config == null ? 2 : Math.max(1, config.updateIntervalSeconds);
        if (now < this.nextCycle) {
            return;
        }
        this.nextCycle = now + interval * 1000L;

        GameMap map = this.hero.isValid() ? this.hero.getMap() : null;
        int mapId = map == null ? -1 : map.getId();
        String mapText = map == null ? "unknown" : map.getShortName() + " (" + mapId + ")";
        String group = config == null || config.serverGroup == null ? "" : config.serverGroup.trim();
        String groupText = group.isEmpty() ? "(empty = every instance)" : group;
        boolean enabled = config != null && config.enabled;

        int[] own = ownCounts(config);
        List<LocalBusView.BusInstance> bus = LocalBusView.read();
        Map<String, Integer> peers = sameMapPeers(bus, mapId, group);

        System.out.println("[Shared Info] cycle | instance: " + instanceName()
                + " | map: " + mapText
                + " | server group: " + groupText
                + " | enabled: " + enabled
                + " | publishing: " + own[0] + " boxes, " + own[1] + " NPCs, " + own[2] + " players"
                + " | peers on this map: " + peers.size()
                + (peers.isEmpty() ? " (nobody else is on this map)" : " " + describePeers(peers))
                + " | merged from peers: " + getSharedBoxes().size() + " boxes, "
                + getSharedNpcs().size() + " NPCs, " + getSharedPlayers().size() + " players"
                + " | bus files: " + bus.size());

        logPeerChanges(peers, mapText);
    }

    private void logPeerChanges(Map<String, Integer> peers, String mapText) {
        if (peers.equals(this.lastPeerCounts)) {
            return;
        }

        StringBuilder changes = new StringBuilder();
        for (Map.Entry<String, Integer> peer : peers.entrySet()) {
            Integer previous = this.lastPeerCounts.get(peer.getKey());
            if (changes.length() > 0) {
                changes.append("; ");
            }
            changes.append(peer.getKey()).append(": ").append(peer.getValue()).append(" entities");
            if (previous == null) {
                changes.append(" (new peer)");
            } else if (previous != peer.getValue().intValue()) {
                changes.append(" (").append(peer.getValue() - previous > 0 ? "+" : "")
                        .append(peer.getValue() - previous).append(')');
            }
        }
        for (String gone : this.lastPeerCounts.keySet()) {
            if (peers.containsKey(gone)) {
                continue;
            }
            if (changes.length() > 0) {
                changes.append("; ");
            }
            changes.append(gone).append(": stopped sharing (left the map or closed)");
        }

        System.out.println("[Shared Info] receive | instance: " + instanceName()
                + " | map: " + mapText
                + " | " + (changes.length() == 0 ? "no peers on this map" : changes.toString()));

        this.lastPeerCounts = new HashMap<>(peers);
    }

    private int[] ownCounts(SharedInfoConfig config) {
        int boxes = 0;
        int npcs = 0;
        int players = 0;
        try {
            if (config == null || config.shareBoxes) {
                for (Box box : this.entities.getBoxes()) {
                    if (box != null && box.isValid()) {
                        boxes++;
                    }
                }
            }
            if (config == null || config.shareNpcs) {
                for (Npc npc : this.entities.getNpcs()) {
                    if (npc != null && npc.isValid()) {
                        npcs++;
                    }
                }
            }
            if (config == null || config.sharePlayers) {
                for (Player player : this.entities.getPlayers()) {
                    if (player != null && player.isValid()) {
                        players++;
                    }
                }
            }
        } catch (RuntimeException error) {
            logError("counting the entities this instance sees", error);
        }
        return new int[] { boxes, npcs, players };
    }

    private Map<String, Integer> sameMapPeers(List<LocalBusView.BusInstance> bus, int mapId, String group) {
        Map<String, Integer> peers = new TreeMap<>();
        if (mapId < 0) {
            return peers;
        }

        String ownName = instanceName();
        for (LocalBusView.BusInstance instance : bus) {
            if (instance.getMapId() != mapId || !sameServerGroup(instance.getServerGroup(), group)) {
                continue;
            }
            if (instance.getName().equalsIgnoreCase(ownName)) {
                continue;
            }
            peers.put(instance.getName(), instance.getEntityCount());
        }
        return peers;
    }

    private static boolean sameServerGroup(String first, String second) {
        String left = first == null ? "" : first.trim();
        String right = second == null ? "" : second.trim();
        return left.equalsIgnoreCase(right);
    }

    private static String describePeers(Map<String, Integer> peers) {
        StringBuilder text = new StringBuilder("[");
        for (Map.Entry<String, Integer> peer : peers.entrySet()) {
            if (text.length() > 1) {
                text.append(", ");
            }
            text.append(peer.getKey()).append(": ").append(peer.getValue()).append(" entities");
        }
        return text.append(']').toString();
    }

    private void logError(String context, Throwable error) {
        String key = context + ": " + error;
        if (key.equals(this.lastError)) {
            return;
        }
        this.lastError = key;

        StringWriter trace = new StringWriter();
        error.printStackTrace(new PrintWriter(trace));

        System.out.println("[Shared Info] ERROR " + context + " | " + error.getClass().getName() + ": "
                + error.getMessage());
        System.out.println(trace);
    }

    private static Path codeSource() {
        try {
            URI location = SharedInfo.class.getProtectionDomain().getCodeSource().getLocation().toURI();
            return Paths.get(location);
        } catch (URISyntaxException | RuntimeException error) {
            return null;
        }
    }

    private static String sha256(Path file) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(Files.readAllBytes(file));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte value : hash) {
                hex.append(Character.forDigit((value >> 4) & 0xF, 16));
                hex.append(Character.forDigit(value & 0xF, 16));
            }
            return hex.toString();
        } catch (IOException | NoSuchAlgorithmException error) {
            return "unavailable (" + error.getClass().getSimpleName() + ")";
        }
    }

    String instanceName() {
        if (this.hero.getEntityInfo() == null || this.hero.getEntityInfo().getUsername() == null) {
            return "unknown";
        }
        return this.hero.getEntityInfo().getUsername();
    }

    String mapLabel() {
        GameMap map = this.hero.isValid() ? this.hero.getMap() : null;
        return map == null ? "unknown" : map.getShortName() + " (" + map.getId() + ")";
    }

    String buildAndSource() {
        return BUILD + " | loaded from: " + this.loadedFrom;
    }

    SharedInfoConfig config() {
        ConfigSetting<SharedInfoConfig> setting = this.configSetting;
        return setting == null ? null : setting.getValue();
    }
}
