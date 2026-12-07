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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import javax.swing.JComponent;

import com.deeme.types.VerifierChecker;
import com.deeme.types.backpage.Utils;
import com.deemeplus.behaviors.sharedinfo.SharedEntity;
import com.deemeplus.behaviors.sharedinfo.SharedInfoBehaviour;
import com.deemeplus.behaviors.sharedinfo.SharedInfoConfig;

import eu.darkbot.api.PluginAPI;
import eu.darkbot.api.config.ConfigSetting;
import eu.darkbot.api.extensions.ExtraMenus;
import eu.darkbot.api.extensions.Feature;
import eu.darkbot.api.extensions.FeatureInfo;
import eu.darkbot.api.extensions.PluginInfo;
import eu.darkbot.api.game.entities.Box;
import eu.darkbot.api.game.entities.FakeEntity;
import eu.darkbot.api.game.entities.Npc;
import eu.darkbot.api.game.other.GameMap;
import eu.darkbot.api.game.other.Location;
import eu.darkbot.api.managers.AuthAPI;
import eu.darkbot.api.managers.EntitiesAPI;
import eu.darkbot.api.managers.ExtensionsAPI;
import eu.darkbot.api.managers.HeroAPI;
import eu.darkbot.api.managers.I18nAPI;

@Feature(name = "Shared Info [PLUS]", description = "Shares the boxes and NPCs seen by each bot with the other bot instances running on the same computer")
public class SharedInfo extends SharedInfoBehaviour implements ExtraMenus {
    /**
     * Build marker written to the bot log when the feature starts, so it is
     * possible to tell at a glance which version of the code is loaded.
     */
    static final String BUILD = "shared-info-2026-12-07.12";

    private static final long STARTUP_RETRY_MILLIS = 10000L;
    /**
     * Fakes are created without a timer (-1 means no timeout) and are expired
     * explicitly with {@code setTimeout(0)} once the peer that reported the
     * entity stops doing so.
     */
    private static final long FAKE_NO_TIMEOUT = -1L;
    private static final long FAKE_SYNC_MILLIS = 1000L;
    private static final java.util.concurrent.atomic.AtomicLong FAKE_ADDRESS =
            new java.util.concurrent.atomic.AtomicLong(0x7F00_0000_0000_0000L);
    /**
     * DarkBot allocates fake entity ids starting at {@link Integer#MIN_VALUE}
     * and counting up. Real boxes use small negative ids and NPCs positive
     * ones, so anything below this threshold is a fake entity.
     */
    private static final int FAKE_ID_THRESHOLD = -1_000_000;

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
    private long nextFakeSync = 0L;
    private Map<String, Integer> lastPeerCounts = new HashMap<>();
    private final Map<String, FakeEntity> fakeEntities = new LinkedHashMap<>();
    private String lastFakeSignature = "";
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
            syncFakeEntities(now);
            logCycle(now);
        } catch (RuntimeException error) {
            logError("tracing the shared information", error);
        }
    }

    /**
     * Boxes and NPCs reported by the other instances are recreated here as fake
     * entities, so the map renderer paints them exactly like the real ones.
     * Players are ignored: DarkBot has no fake player entity.
     */
    private void syncFakeEntities(long now) {
        if (now < this.nextFakeSync) {
            return;
        }
        this.nextFakeSync = now + FAKE_SYNC_MILLIS;

        SharedInfoConfig config = config();
        if (config == null || !config.enabled) {
            clearFakeEntities();
            return;
        }

        try {
            Set<String> current = new HashSet<>();
            for (SharedEntity entity : getSharedEntities()) {
                if (!isShareable(entity)) {
                    continue;
                }

                String key = fakeKey(entity);
                FakeEntity fake = this.fakeEntities.get(key);
                if (fake == null || !fake.isValid()) {
                    // DarkBot removes a fake when it is selected or when its
                    // keep-alive expires; recreate it while the peer still
                    // reports the entity.
                    fake = createFakeEntity(entity);
                    if (fake == null) {
                        continue;
                    }
                    this.fakeEntities.put(key, fake);
                } else {
                    fake.setLocation(Location.of(entity.getX(), entity.getY()));
                }
                current.add(key);
            }

            // Entities that are no longer shared are expired right away.
            expireFakesNotIn(current);
            logFakeEntities();
        } catch (RuntimeException error) {
            logError("creating the shared fake entities", error);
        }
    }

    private FakeEntity createFakeEntity(SharedEntity entity) {
        String name = entity.getName() == null ? "" : entity.getName().trim();
        if (name.isEmpty()) {
            name = entity.getType() == SharedEntity.Type.BOX ? "Box" : "NPC";
        }

        try {
            FakeEntity.Builder builder = this.entities.fakeEntityBuilder()
                    .keepAlive(FAKE_NO_TIMEOUT)
                    // The shared entity was seen by another instance: keep it
                    // on screen until it expires instead of removing it as
                    // soon as this bot selects it.
                    .removeOnSelect(false)
                    .location(Location.of(entity.getX(), entity.getY()));

            FakeEntity fake = entity.getType() == SharedEntity.Type.BOX ? builder.box(name) : builder.npc(name);
            if (fake != null) {
                // DarkBot compares entity addresses with the hero and pet ones
                // when cleaning up. Fakes have address 0 and bots without a pet
                // have pet address 0 too, so the fake is removed right away.
                // Give it a unique, non-zero address to keep it alive.
                long fakeAddress = 0L;
                if (fake instanceof com.github.manolo8.darkbot.core.entities.Entity) {
                    com.github.manolo8.darkbot.core.entities.Entity core =
                            (com.github.manolo8.darkbot.core.entities.Entity) fake;
                    core.address = FAKE_ADDRESS.incrementAndGet();
                    fakeAddress = core.address;
                }
                System.out.println("[Shared Info] fake-created | " + entity.getType() + " " + name
                        + " | id: " + fake.getId()
                        + " | address: " + fakeAddress
                        + " | at: " + Math.round(entity.getX()) + "," + Math.round(entity.getY())
                        + " | from: " + entity.getSource());
            }
            return fake;
        } catch (RuntimeException error) {
            logError("creating a fake " + entity.getType() + " for " + name, error);
            return null;
        }
    }

    private void expireFakesNotIn(Set<String> current) {
        java.util.Iterator<Map.Entry<String, FakeEntity>> iterator = this.fakeEntities.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, FakeEntity> entry = iterator.next();
            if (current.contains(entry.getKey())) {
                continue;
            }
            expire(entry.getValue());
            iterator.remove();
        }
    }

    private void clearFakeEntities() {
        for (FakeEntity fake : this.fakeEntities.values()) {
            expire(fake);
        }
        this.fakeEntities.clear();
        this.lastFakeSignature = "";
    }

    private static void expire(FakeEntity fake) {
        if (fake == null) {
            return;
        }
        // setTimeout(0) is not usable: DarkBot's Timer requires a positive
        // fuse. Marking the entity as removed is what EntityList checks on
        // every tick to drop it from the boxes/npcs lists.
        if (fake instanceof com.github.manolo8.darkbot.core.entities.Entity) {
            ((com.github.manolo8.darkbot.core.entities.Entity) fake).removed();
        }
    }

    /**
     * Fake entities created from the shared list have negative ids; they must
     * not be turned into fakes again, or every instance would echo them back.
     */
    private static boolean isShareable(SharedEntity entity) {
        if (entity == null || entity.getType() == null || entity.getId() < FAKE_ID_THRESHOLD) {
            return false;
        }
        return entity.getType() == SharedEntity.Type.BOX || entity.getType() == SharedEntity.Type.NPC;
    }

    private static String fakeKey(SharedEntity entity) {
        // NPC ids are stable across instances. Box ids are local to each bot,
        // so a box is identified by its type and position instead.
        if (entity.getType() == SharedEntity.Type.NPC && entity.getId() > FAKE_ID_THRESHOLD
                && entity.getId() != 0) {
            return "NPC:" + entity.getId();
        }
        return entity.getType().name() + ":" + entity.getName() + ":" + Math.round(entity.getX()) + ":"
                + Math.round(entity.getY());
    }

    /**
     * Prints one line whenever the number of fake entities changes, so the
     * shared markers can be verified from the bot log.
     */
    private void logFakeEntities() {
        int boxes = 0;
        int npcs = 0;
        for (Map.Entry<String, FakeEntity> entry : this.fakeEntities.entrySet()) {
            FakeEntity fake = entry.getValue();
            if (fake == null || !fake.isValid()) {
                continue;
            }
            if (entry.getKey().startsWith("BOX:")) {
                boxes++;
            } else {
                npcs++;
            }
        }

        String signature = mapLabel() + "|" + boxes + "|" + npcs;
        if (signature.equals(this.lastFakeSignature)) {
            return;
        }
        this.lastFakeSignature = signature;

        System.out.println("[Shared Info] fake | instance: " + instanceName()
                + " | map: " + mapLabel()
                + " | fake entities alive on the map: " + boxes + " boxes, " + npcs + " NPCs"
                + " (players are not shared)"
                + (boxes + npcs == 0 ? " | nothing shared by the other instances right now" : ""));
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
                + " | publishing: " + own[0] + " boxes, " + own[1] + " NPCs"
                + " | peers on this map: " + peers.size()
                + (peers.isEmpty() ? " (nobody else is on this map)" : " " + describePeers(peers))
                + " | merged from peers: " + getSharedBoxes().size() + " boxes, "
                + getSharedNpcs().size() + " NPCs"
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
        try {
            if (config == null || config.shareBoxes) {
                for (Box box : this.entities.getBoxes()) {
                    if (box != null && box.isValid() && !FakeEntity.isFakeEntity(box)) {
                        boxes++;
                    }
                }
            }
            if (config == null || config.shareNpcs) {
                for (Npc npc : this.entities.getNpcs()) {
                    if (npc != null && npc.isValid() && !FakeEntity.isFakeEntity(npc)) {
                        npcs++;
                    }
                }
            }
        } catch (RuntimeException error) {
            logError("counting the entities this instance sees", error);
        }
        return new int[] { boxes, npcs };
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
