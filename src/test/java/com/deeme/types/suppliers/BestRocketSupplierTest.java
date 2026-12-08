package com.deeme.types.suppliers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.deeme.behaviours.bestrocket.BestRocketConfig;
import com.deeme.types.SharedFunctions;

import eu.darkbot.api.PluginAPI;
import eu.darkbot.api.config.ConfigSetting;
import eu.darkbot.api.config.types.PercentRange;
import eu.darkbot.api.game.entities.Ship;
import eu.darkbot.api.game.items.Item;
import eu.darkbot.api.game.items.ItemFlag;
import eu.darkbot.api.game.items.SelectableItem;
import eu.darkbot.api.game.items.SelectableItem.Rocket;
import eu.darkbot.api.game.enums.EntityEffect;
import eu.darkbot.api.game.other.Health;
import eu.darkbot.api.game.other.Locatable;
import eu.darkbot.api.game.other.Location;
import eu.darkbot.api.game.other.LocationInfo;
import eu.darkbot.api.managers.ConfigAPI;
import eu.darkbot.api.managers.HeroAPI;
import eu.darkbot.api.managers.HeroItemsAPI;

class BestRocketSupplierTest {

    private HeroAPI hero;
    private HeroItemsAPI items;
    private BestRocketSupplier supplier;
    private BestRocketConfig config;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        PluginAPI api = mock(PluginAPI.class);
        hero = mock(HeroAPI.class);
        items = mock(HeroItemsAPI.class);
        ConfigAPI configAPI = mock(ConfigAPI.class);
        ConfigSetting<PercentRange> repairRange = mock(ConfigSetting.class);
        PercentRange range = mock(PercentRange.class);

        when(range.getMin()).thenReturn(0.5);
        when(repairRange.getValue()).thenReturn(range);
        doReturn(repairRange).when(configAPI).requireConfig(anyString());
        when(api.requireAPI(HeroItemsAPI.class)).thenReturn(items);
        when(api.requireAPI(HeroAPI.class)).thenReturn(hero);
        when(api.requireAPI(ConfigAPI.class)).thenReturn(configAPI);

        supplier = new BestRocketSupplier(api);
        config = new BestRocketConfig();
        ConfigSetting<BestRocketConfig> setting = mock(ConfigSetting.class);
        when(setting.getValue()).thenReturn(config);
        supplier.setConfig(setting);
    }

    private Ship target() {
        Ship ship = mock(Ship.class);
        LocationInfo location = mock(LocationInfo.class);
        Location current = mock(Location.class);
        Health health = mock(Health.class);

        when(ship.isValid()).thenReturn(true);
        when(ship.getLocationInfo()).thenReturn(location);
        when(location.getCurrent()).thenReturn(current);
        when(current.distanceTo(any(Locatable.class))).thenReturn(100.0);
        when(health.getShield()).thenReturn(0);
        when(health.hpPercent()).thenReturn(1.0);
        when(ship.getHealth()).thenReturn(health);

        LocationInfo heroLocation = mock(LocationInfo.class);
        when(heroLocation.getCurrent()).thenReturn(mock(Location.class));
        when(hero.getLocationInfo()).thenReturn(heroLocation);
        when(hero.getSpeed()).thenReturn(200);
        when(hero.getHealth()).thenReturn(health);
        when(hero.distanceTo(any(Locatable.class))).thenReturn(1000.0);
        return ship;
    }

    private void allItemsAvailable() {
        when(items.getItem(any(SelectableItem.class), any(ItemFlag.class),
                any(ItemFlag.class), any(ItemFlag.class)))
                .thenReturn(Optional.of(mock(Item.class)));
    }

    @Test
    void returnsTheConfiguredDefaultRocketForNoTarget() {
        config.npcRocket = Rocket.R_310.getId();

        assertSame(SharedFunctions.getItemById(Rocket.R_310.getId()), supplier.getBestRocket(null, false));
    }

    @Test
    void returnsTheDefaultRocketForAnInvalidTarget() {
        config.npcRocket = Rocket.R_310.getId();
        Ship ship = mock(Ship.class);
        when(ship.isValid()).thenReturn(false);

        assertSame(SharedFunctions.getItemById(Rocket.R_310.getId()), supplier.getBestRocket(ship, false));
    }

    @Test
    void returnsTheDefaultRocketForAnInvulnerableTarget() {
        config.npcRocket = Rocket.R_310.getId();
        Ship ship = target();
        when(ship.hasEffect(any(EntityEffect.class))).thenReturn(false);
        when(ship.hasEffect(EntityEffect.ISH)).thenReturn(true);

        assertSame(SharedFunctions.getItemById(Rocket.R_310.getId()), supplier.getBestRocket(ship, false));
    }

    @Test
    void usesTheHighestDamageRocketForPlayers() {
        allItemsAvailable();

        assertEquals(Rocket.SP_100X, supplier.getBestRocket(target(), false));
    }

    @Test
    void usesTheHighestDamageRocketForNpcs() {
        allItemsAvailable();
        config.rocketsToUseNPCs = java.util.EnumSet.allOf(Rocket.class);

        assertEquals(Rocket.BDR_1211, supplier.getBestRocket(target(), true));
    }

    @Test
    void skipsRocketsThatAreNotInTheNpcList() {
        allItemsAvailable();
        config.rocketsToUseNPCs.add(Rocket.R_310);

        assertEquals(Rocket.R_310, supplier.getBestRocket(target(), true));
    }

    @Test
    void usesTheDefaultRocketWhenNoRocketIsAvailable() {
        config.npcRocket = Rocket.R_310.getId();
        when(items.getItem(any(SelectableItem.class), any(ItemFlag.class),
                any(ItemFlag.class), any(ItemFlag.class)))
                .thenReturn(Optional.empty());

        assertSame(SharedFunctions.getItemById(Rocket.R_310.getId()), supplier.getBestRocket(target(), false));
    }

    @Test
    void usesTheWorstRocketThatIsAvailable() {
        allItemsAvailable();
        config.rocketsToUseNPCs = java.util.EnumSet.allOf(Rocket.class);

        assertEquals(Rocket.WIZ_X, supplier.getWorstRocket(false));
        assertEquals(Rocket.R_310, supplier.getWorstRocket(true));
    }

    @Test
    void usesTheSr5RocketAgainstAStrongShield() {
        allItemsAvailable();
        Ship ship = target();
        when(ship.getHealth().getShield()).thenReturn(1_000_000);

        assertEquals(Rocket.SR_5, supplier.getBestRocket(ship, false));
    }

    @Test
    void usesARocketFromTheDefaultListWhenTheConfigIsMissing() {
        PluginAPI api = mock(PluginAPI.class);
        HeroItemsAPI heroItems = mock(HeroItemsAPI.class);
        HeroAPI heroApi = mock(HeroAPI.class);
        ConfigAPI configAPI = mock(ConfigAPI.class);
        when(api.requireAPI(HeroItemsAPI.class)).thenReturn(heroItems);
        when(api.requireAPI(HeroAPI.class)).thenReturn(heroApi);
        when(api.requireAPI(ConfigAPI.class)).thenReturn(configAPI);
        doReturn(mock(ConfigSetting.class)).when(configAPI).requireConfig(anyString());
        when(heroItems.getItem(any(SelectableItem.class), any(ItemFlag.class),
                any(ItemFlag.class), any(ItemFlag.class))).thenReturn(Optional.empty());
        LocationInfo heroLocation = mock(LocationInfo.class);
        when(heroLocation.getCurrent()).thenReturn(mock(Location.class));
        when(heroApi.getLocationInfo()).thenReturn(heroLocation);

        BestRocketSupplier plain = new BestRocketSupplier(api, "");

        assertNull(plain.getBestRocket(target(), false));
        assertNull(plain.getWorstRocket(true));
    }
}
