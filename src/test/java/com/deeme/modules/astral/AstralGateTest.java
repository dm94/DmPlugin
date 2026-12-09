package com.deeme.modules.astral;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.deeme.testutil.ReflectionSupport;
import com.deeme.types.ConditionsManagement;
import com.deeme.types.suppliers.AmmoSupplier;
import com.deeme.types.suppliers.BestRocketSupplier;
import com.deemeplus.modules.astral.AstralPlus;

import eu.darkbot.api.PluginAPI;
import eu.darkbot.api.config.ConfigSetting;
import eu.darkbot.api.game.entities.Npc;
import eu.darkbot.api.game.entities.Portal;
import eu.darkbot.api.game.enums.EntityEffect;
import eu.darkbot.api.game.items.Item;
import eu.darkbot.api.game.items.ItemCategory;
import eu.darkbot.api.game.other.Area;
import eu.darkbot.api.game.other.GameMap;
import eu.darkbot.api.game.other.Health;
import eu.darkbot.api.game.other.Locatable;
import eu.darkbot.api.game.other.Lockable;
import eu.darkbot.api.game.other.Location;
import eu.darkbot.api.managers.AttackAPI;
import eu.darkbot.api.managers.BotAPI;
import eu.darkbot.api.managers.HeroAPI;
import eu.darkbot.api.managers.HeroItemsAPI;
import eu.darkbot.api.managers.MovementAPI;
import eu.darkbot.api.managers.PetAPI;
import eu.darkbot.api.managers.StarSystemAPI;

/**
 * Tests the parts of {@link AstralGate} that are not the private PLUS module.
 * {@link AstralPlus} (private.jar) is mocked as empty: every method returns
 * its Java default, as if the private part were not implemented.
 */
class AstralGateTest {

    private AstralGate gate;
    private HeroAPI hero;
    private BotAPI bot;
    private MovementAPI movement;
    private AttackAPI attacker;
    private HeroItemsAPI items;
    private StarSystemAPI starSystem;
    private ConditionsManagement conditions;
    private AstralPlus astralPlus;
    private AmmoSupplier ammoSupplier;
    private BestRocketSupplier rocketSupplier;
    private ConfigSetting<Integer> maxCircleIterations;
    private AstralConfig config;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        gate = ReflectionSupport.newInstance(AstralGate.class);
        hero = mock(HeroAPI.class);
        bot = mock(BotAPI.class);
        movement = mock(MovementAPI.class);
        attacker = mock(AttackAPI.class);
        items = mock(HeroItemsAPI.class);
        starSystem = mock(StarSystemAPI.class);
        conditions = mock(ConditionsManagement.class);
        astralPlus = mock(AstralPlus.class);
        ammoSupplier = mock(AmmoSupplier.class);
        rocketSupplier = mock(BestRocketSupplier.class);
        maxCircleIterations = mock(ConfigSetting.class);
        config = new AstralConfig();

        ReflectionSupport.set(gate, "api", mock(PluginAPI.class));
        ReflectionSupport.set(gate, "heroapi", hero);
        ReflectionSupport.set(gate, "bot", bot);
        ReflectionSupport.set(gate, "movement", movement);
        ReflectionSupport.set(gate, "attacker", attacker);
        ReflectionSupport.set(gate, "pet", mock(PetAPI.class));
        ReflectionSupport.set(gate, "items", items);
        ReflectionSupport.set(gate, "starSystem", starSystem);
        ReflectionSupport.set(gate, "conditionsManagement", conditions);
        ReflectionSupport.set(gate, "maxCircleIterations", maxCircleIterations);
        ReflectionSupport.set(gate, "ammoKey", mock(ConfigSetting.class));
        ReflectionSupport.set(gate, "astralPlus", astralPlus);
        ReflectionSupport.set(gate, "ammoSupplier", ammoSupplier);
        ReflectionSupport.set(gate, "rocketSupplier", rocketSupplier);
        ReflectionSupport.set(gate, "astralConfig", config);
        ReflectionSupport.set(gate, "portals", Collections.emptyList());
        ReflectionSupport.set(gate, "npcs", Collections.emptyList());
        ReflectionSupport.set(gate, "currentStatus", state("WAIT"));
        ReflectionSupport.set(gate, "nextCPUCheck", 0L);
        ReflectionSupport.set(gate, "nextWaveCheck", 0L);
        ReflectionSupport.set(gate, "waveHasBeenAwaited", false);
        ReflectionSupport.set(gate, "repairShield", false);
        ReflectionSupport.set(gate, "lastRadius", 0.0);
        when(maxCircleIterations.getValue()).thenReturn(1);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static Object state(String name) {
        try {
            Class<?> type = Class.forName("com.deeme.modules.astral.AstralGate$State");
            return Enum.valueOf((Class) type, name);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    private Object call(String method, Class<?>[] types, Object... args) {
        return ReflectionSupport.call(gate, method, types, args);
    }

    private boolean callBoolean(String method, Class<?>[] types, Object... args) {
        return (Boolean) call(method, types, args);
    }

    private static Npc npc(double hpPercent, boolean ish, double radius, double priority) {
        Npc npc = mock(Npc.class);
        Health health = mock(Health.class);
        when(health.hpPercent()).thenReturn(hpPercent);
        when(npc.getHealth()).thenReturn(health);
        when(npc.hasEffect(EntityEffect.ISH)).thenReturn(ish);
        when(npc.hasEffect(EntityEffect.NPC_ISH)).thenReturn(false);
        eu.darkbot.api.config.types.NpcInfo info = mock(eu.darkbot.api.config.types.NpcInfo.class);
        when(info.getRadius()).thenReturn(radius);
        when(info.getPriority()).thenReturn((int) priority);
        when(npc.getInfo()).thenReturn(info);
        when(npc.isValid()).thenReturn(true);
        when(npc.getId()).thenReturn(1);
        eu.darkbot.api.game.other.LocationInfo locationInfo = mock(
                eu.darkbot.api.game.other.LocationInfo.class);
        when(npc.getLocationInfo()).thenReturn(locationInfo);
        when(locationInfo.getCurrent()).thenReturn(mock(Location.class));
        return npc;
    }

    private static GameMap map(String shortName, boolean gg) {
        GameMap map = mock(GameMap.class);
        when(map.getShortName()).thenReturn(shortName);
        when(map.isGG()).thenReturn(gg);
        when(map.getId()).thenReturn(1);
        when(map.getName()).thenReturn(shortName);
        return map;
    }

    @Test
    void describesItself() {
        assertTrue(gate.instructions().contains("PLUS"));
        assertEquals(ExtraNpcFlags.values().length, gate.values().length);
    }

    @Test
    void reportsItsStatus() {
        when(attacker.getStatus()).thenReturn("idle");

        String status = gate.getStatus();

        assertTrue(status.startsWith("Astral | "));
        assertTrue(status.contains("idle"));
        assertEquals(status, gate.getStoppedStatus());
    }

    @Test
    void canRefreshOnlyOnHomeMaps() {
        GameMap home = map("1-1", false);
        when(starSystem.getCurrentMap()).thenReturn(home);
        assertTrue(gate.canRefresh());

        GameMap astral = map("GG Astral", true);
        when(starSystem.getCurrentMap()).thenReturn(astral);
        assertFalse(gate.canRefresh());
    }

    @Test
    void detectsTheAstralMap() {
        GameMap astral = map("GG Astral", true);
        when(hero.getMap()).thenReturn(astral);
        assertTrue(callBoolean("isAstral", new Class<?>[0]));

        GameMap home = map("1-1", false);
        when(hero.getMap()).thenReturn(home);
        assertFalse(callBoolean("isAstral", new Class<?>[0]));

        when(hero.getMap()).thenReturn(null);
        assertFalse(callBoolean("isAstral", new Class<?>[0]));
    }

    @Test
    void detectsLowHealthNpcs() {
        Npc low = npc(0.1, false, 500, 1);
        assertTrue(callBoolean("isLowHealh", new Class<?>[] { Npc.class }, low));

        Npc high = npc(0.9, false, 500, 1);
        assertFalse(callBoolean("isLowHealh", new Class<?>[] { Npc.class }, high));
    }

    @Test
    void detectsIshOrAllLowLife() {
        Npc ish = npc(0.9, true, 500, 1);
        ReflectionSupport.set(gate, "npcs", Collections.singletonList(ish));
        assertTrue(callBoolean("allLowLifeOrISH", new Class<?>[] { boolean.class }, true));
        assertFalse(callBoolean("allLowLifeOrISH", new Class<?>[] { boolean.class }, false));

        Npc low1 = npc(0.1, false, 500, 1);
        Npc low2 = npc(0.2, false, 500, 2);
        ReflectionSupport.set(gate, "npcs", Arrays.asList(low1, low2));
        assertTrue(callBoolean("allLowLifeOrISH", new Class<?>[] { boolean.class }, true));

        Npc healthy = npc(0.9, false, 500, 1);
        ReflectionSupport.set(gate, "npcs", Collections.singletonList(healthy));
        assertFalse(callBoolean("allLowLifeOrISH", new Class<?>[] { boolean.class }, true));
    }

    @Test
    void picksThePreferredNpc() {
        Npc first = npc(0.9, false, 500, 5);
        Npc second = npc(0.9, false, 500, 1);
        when(hero.distanceTo(any(Locatable.class))).thenReturn(100.0);
        ReflectionSupport.set(gate, "npcs", Arrays.asList(first, second));

        assertEquals(second, call("bestNpc", new Class<?>[0]));
    }

    @Test
    void picksTheClosestNpcWhenNoneIsPreferred() {
        Npc far = npc(0.9, false, 500, 1);
        Npc near = npc(0.9, false, 500, 1);
        when(far.getLocationInfo().getCurrent().distanceTo(any(Locatable.class))).thenReturn(900.0);
        when(near.getLocationInfo().getCurrent().distanceTo(any(Locatable.class))).thenReturn(100.0);
        ReflectionSupport.set(gate, "npcs", Arrays.asList(far, near));

        assertEquals(near, call("closestNpc", new Class<?>[0]));
    }

    @Test
    void findsATargetWhenNpcsExist() {
        Npc healthy = npc(0.9, false, 500, 1);
        when(hero.distanceTo(any(Locatable.class))).thenReturn(100.0);
        ReflectionSupport.set(gate, "npcs", Collections.singletonList(healthy));
        config.alwaysTheClosestNPC = true;

        callBoolean("findTarget", new Class<?>[0]);

        verify(attacker).setTarget(healthy);
    }

    @Test
    void clearsTheTargetWhenNothingIsOnTheMap() {
        assertFalse(callBoolean("findTarget", new Class<?>[0]));

        verify(attacker).setTarget(null);
    }

    @Test
    void repairsUseAFarRadius() {
        ReflectionSupport.set(gate, "repairShield", true);

        assertEquals(1500.0, (Double) call("getRadius", new Class<?>[] { Lockable.class },
                mock(Lockable.class)), 0.001);
    }

    @Test
    void theRadiusOfANonNpcIsTheMinimum() {
        config.radioMin = 560;

        assertEquals(560.0, (Double) call("getRadius", new Class<?>[] { Lockable.class },
                mock(Lockable.class)), 0.001);
    }

    @Test
    void aSmallNpcRadiusIsRaisedToTheMinimum() {
        config.radioMin = 560;
        Npc small = npc(1.0, false, 100, 1);
        when(attacker.modifyRadius(560.0)).thenReturn(600.0);

        assertEquals(600.0, (Double) call("getRadius", new Class<?>[] { Lockable.class }, small), 0.001);
    }

    @Test
    void exactZerosAreNotConfusedWithNulls() {
        config.radioMin = 0;
        when(attacker.modifyRadius(0.0)).thenReturn(0.0);

        assertEquals(0.0, (Double) call("getRadius", new Class<?>[] { Lockable.class },
                npc(1.0, false, 0, 1)), 0.001);
    }

    @Test
    void specialAmmoLogicIsOffForOtherModes() {
        config.useBestAmmoLogic = BestAmmoConfig.ALWAYS;

        assertFalse(callBoolean("useSpecialLogic", new Class<?>[0]));
    }

    @Test
    void specialAmmoLogicTriggersOnHighRift() {
        config.useBestAmmoLogic = BestAmmoConfig.SPECIAL_LOGIC;
        when(astralPlus.getRift()).thenReturn(15);

        assertTrue(callBoolean("useSpecialLogic", new Class<?>[0]));
    }

    @Test
    void specialAmmoLogicTriggersOnLowHp() {
        config.useBestAmmoLogic = BestAmmoConfig.SPECIAL_LOGIC;
        when(astralPlus.getRift()).thenReturn(1);
        Health health = mock(Health.class);
        when(health.hpPercent()).thenReturn(0.1);
        when(hero.getHealth()).thenReturn(health);

        assertTrue(callBoolean("useSpecialLogic", new Class<?>[0]));
    }

    @Test
    void specialAmmoLogicNeedsAValidTarget() {
        config.useBestAmmoLogic = BestAmmoConfig.SPECIAL_LOGIC;
        Health health = mock(Health.class);
        when(health.hpPercent()).thenReturn(0.9);
        when(hero.getHealth()).thenReturn(health);
        when(hero.getLocalTarget()).thenReturn(null);

        assertFalse(callBoolean("useSpecialLogic", new Class<?>[0]));
    }

    @Test
    void specialAmmoLogicFollowsAFastShieldedTarget() {
        config.useBestAmmoLogic = BestAmmoConfig.SPECIAL_LOGIC;
        Health health = mock(Health.class);
        when(health.hpPercent()).thenReturn(0.9);
        when(health.shieldPercent()).thenReturn(0.5);
        when(hero.getHealth()).thenReturn(health);
        eu.darkbot.api.game.entities.Pet target = mock(eu.darkbot.api.game.entities.Pet.class);
        when(target.isValid()).thenReturn(true);
        when(target.getSpeed()).thenReturn(500);
        when(hero.getSpeed()).thenReturn(300);
        when(hero.getLocalTarget()).thenReturn(target);

        assertTrue(callBoolean("useSpecialLogic", new Class<?>[0]));
    }

    @Test
    void canMoveFixNeedsAllFiveDirections() {
        when(movement.canMove(anyDouble(), anyDouble())).thenReturn(true);
        when(movement.canMove(any(Locatable.class))).thenReturn(true);

        assertTrue(callBoolean("canMoveFix", new Class<?>[] { Locatable.class }, mock(Locatable.class)));

        when(movement.canMove(any(Locatable.class))).thenReturn(false);
        assertFalse(callBoolean("canMoveFix", new Class<?>[] { Locatable.class }, mock(Locatable.class)));
    }

    @Test
    void changeAmmoWithBestAmmoAlwaysSwitches() {
        config.useBestAmmoLogic = BestAmmoConfig.ALWAYS;

        assertTrue(callBoolean("changeAmmo", new Class<?>[0]));
        verify(conditions).useSelectableReadyWhenReady(any());
    }

    @Test
    void changeAmmoRefillsALowLaser() {
        config.defaultLaser = "ammunition_laser_lcb-10";
        Item laser = mock(Item.class);
        when(laser.isSelected()).thenReturn(true);
        when(laser.getQuantity()).thenReturn(10.0);
        doReturn(Collections.singletonList(laser)).when(items).getItems(ItemCategory.LASERS);
        when(ammoSupplier.getReverse()).thenReturn(null);

        assertTrue(callBoolean("changeAmmo", new Class<?>[0]));
    }

    @Test
    void changeAmmoLeavesAFullLoadoutAlone() {
        Item laser = mock(Item.class);
        when(laser.getId()).thenReturn("laser");
        when(laser.isSelected()).thenReturn(true);
        when(laser.getQuantity()).thenReturn(5000.0);
        Item rocket = mock(Item.class);
        when(rocket.isSelected()).thenReturn(true);
        when(rocket.getQuantity()).thenReturn(5000.0);
        doReturn(Collections.singletonList(laser)).when(items).getItems(ItemCategory.LASERS);
        doReturn(Collections.singletonList(rocket)).when(items).getItems(ItemCategory.ROCKETS);

        assertFalse(callBoolean("changeAmmo", new Class<?>[0]));
    }

    @Test
    void goesToTheMiddleOfTheMap() {
        Area.Rectangle bounds = mock(Area.Rectangle.class);
        when(starSystem.getCurrentMapBounds()).thenReturn(bounds);
        when(hero.distanceTo(any(Locatable.class))).thenReturn(1000.0);
        when(movement.canMove(anyDouble(), anyDouble())).thenReturn(true);
        when(movement.canMove(any(Locatable.class))).thenReturn(true);
        when(movement.isMoving()).thenReturn(false);

        call("goToTheMiddle", new Class<?>[0]);

        verify(movement).moveTo(any(Locatable.class));
    }

    @Test
    void doesNotGoToTheMiddleWhenAlreadyClose() {
        Area.Rectangle bounds = mock(Area.Rectangle.class);
        when(starSystem.getCurrentMapBounds()).thenReturn(bounds);
        when(hero.distanceTo(any(Locatable.class))).thenReturn(100.0);

        call("goToTheMiddle", new Class<?>[0]);

        verify(movement, never()).moveTo(any(Locatable.class));
    }

    @Test
    void stopsTheBotWhenTheShipCannotBeChosen() {
        GameMap astral = map("GG Astral", true);
        when(hero.getMap()).thenReturn(astral);
        when(astralPlus.isValidShip()).thenReturn(false);
        when(astralPlus.autoChooseShip(any())).thenReturn(false);

        gate.onTickModule();

        verify(bot).setRunning(false);
        assertTrue(gate.getStatus().contains("Choose a ship"));
    }

    @Test
    void doesNothingOnAnEmptyHomeMap() {
        GameMap home = map("1-1", false);
        when(hero.getMap()).thenReturn(home);

        gate.onTickModule();

        verify(bot, never()).setModule(any());
        verify(astralPlus, never()).isValidShip();
    }

    @Test
    void travelsToTheAstralMapThroughItsPortal() {
        GameMap astral = map("GG Astral", true);
        GameMap home = map("1-1", false);
        when(hero.getMap()).thenReturn(home);
        when(starSystem.findMap("GG Astral")).thenReturn(Optional.of(astral));
        when(starSystem.getCurrentMap()).thenReturn(home);
        Portal portal = mock(Portal.class);
        when(portal.getTargetMap()).thenReturn(Optional.of(astral));
        ReflectionSupport.set(gate, "portals", Collections.singletonList(portal));
        eu.darkbot.shared.modules.MapModule mapModule = mock(eu.darkbot.shared.modules.MapModule.class);
        PluginAPI api = mock(PluginAPI.class);
        when(api.requireInstance(eu.darkbot.shared.modules.MapModule.class)).thenReturn(mapModule);
        when(bot.setModule(any())).thenReturn(mapModule);
        ReflectionSupport.set(gate, "api", api);

        gate.onTickModule();

        verify(bot).setModule(mapModule);
        verify(mapModule).setTarget(astral);
    }
}
