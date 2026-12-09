package com.deeme.types.suppliers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.deeme.behaviours.defense.AmmoConfig;

import eu.darkbot.api.PluginAPI;
import eu.darkbot.api.game.items.Item;
import eu.darkbot.api.game.items.ItemFlag;
import eu.darkbot.api.game.items.ItemTimer;
import eu.darkbot.api.game.items.SelectableItem;
import eu.darkbot.api.game.items.SelectableItem.Laser;
import eu.darkbot.api.game.other.Health;
import eu.darkbot.api.game.other.Lockable;
import eu.darkbot.api.managers.HeroAPI;
import eu.darkbot.api.managers.HeroItemsAPI;

class DefenseLaserSupplierTest {

    private final PluginAPI api = mock(PluginAPI.class);
    private final HeroAPI hero = mock(HeroAPI.class);
    private final HeroItemsAPI items = mock(HeroItemsAPI.class);

    private static Item item(double quantity, ItemTimer timer) {
        Item item = mock(Item.class);
        when(item.getQuantity()).thenReturn(quantity);
        when(item.getTimer()).thenReturn(timer);
        return item;
    }

    private void available(Map<Laser, Item> stock) {
        when(items.getItem(any(SelectableItem.class), any(ItemFlag.class), any(ItemFlag.class),
                any(ItemFlag.class))).thenAnswer(invocation -> {
                    Laser laser = invocation.getArgument(0);
                    return Optional.ofNullable(stock.get(laser));
                });
    }

    private DefenseLaserSupplier supplier(AmmoConfig config) {
        return new DefenseLaserSupplier(api, hero, items, config);
    }

    @Test
    void prefersRcbWhenEnabledAndAvailable() {
        AmmoConfig config = new AmmoConfig();
        config.useRCB = true;
        config.useRSB = true;

        Map<Laser, Item> stock = new HashMap<>();
        stock.put(Laser.RCB_140, item(300, null));
        stock.put(Laser.RSB_75, item(300, null));
        available(stock);

        assertEquals(Laser.RCB_140, supplier(config).get());
    }

    @Test
    void fallsBackToRsbWhenRcbIsNotEnabled() {
        AmmoConfig config = new AmmoConfig();
        config.useRCB = true;
        config.useRSB = true;

        Map<Laser, Item> stock = new HashMap<>();
        stock.put(Laser.RSB_75, item(300, null));
        available(stock);

        assertEquals(Laser.RSB_75, supplier(config).get());
    }

    @Test
    void ignoresAmmoThatIsStillCoolingDown() {
        AmmoConfig config = new AmmoConfig();
        config.useRCB = true;

        ItemTimer coolingDown = mock(ItemTimer.class);
        when(coolingDown.getAvailableIn()).thenReturn(5000.0);

        Map<Laser, Item> stock = new HashMap<>();
        stock.put(Laser.RCB_140, item(300, coolingDown));
        available(stock);

        assertEquals(Laser.UCB_100, supplier(config).get());
    }

    @Test
    void usesSabWhenTheHeroShieldIsLowAndTheTargetHasShield() {
        AmmoConfig config = new AmmoConfig();
        config.sab.ENABLED = true;
        config.sab.PERCENT = 0.8;
        config.sab.NPC_AMOUNT = 1000;

        Health heroHealth = mock(Health.class);
        when(heroHealth.shieldPercent()).thenReturn(0.2);
        when(hero.getHealth()).thenReturn(heroHealth);

        Health targetHealth = mock(Health.class);
        when(targetHealth.getShield()).thenReturn(5000);
        Lockable target = mock(Lockable.class);
        when(target.getHealth()).thenReturn(targetHealth);
        when(hero.getLocalTarget()).thenReturn(target);

        Map<Laser, Item> stock = new HashMap<>();
        stock.put(Laser.SAB_50, item(500, null));
        available(stock);

        assertEquals(Laser.SAB_50, supplier(config).get());
    }

    @Test
    void keepsTheDefaultLaserWhenSabIsDisabled() {
        AmmoConfig config = new AmmoConfig();
        config.sab.ENABLED = false;

        Health heroHealth = mock(Health.class);
        when(heroHealth.shieldPercent()).thenReturn(0.0);
        when(hero.getHealth()).thenReturn(heroHealth);

        Health targetHealth = mock(Health.class);
        when(targetHealth.getShield()).thenReturn(5000);
        Lockable target = mock(Lockable.class);
        when(target.getHealth()).thenReturn(targetHealth);
        when(hero.getLocalTarget()).thenReturn(target);

        Map<Laser, Item> stock = new HashMap<>();
        stock.put(Laser.SAB_50, item(500, null));
        available(stock);

        assertEquals(Laser.UCB_100, supplier(config).get());
    }

    @Test
    void respectsTheConfiguredDefaultLaser() {
        AmmoConfig config = new AmmoConfig();
        config.defaultLaser = Laser.MCB_25.getId();
        available(new HashMap<>());

        assertEquals(Laser.MCB_25, supplier(config).get());
    }
}
