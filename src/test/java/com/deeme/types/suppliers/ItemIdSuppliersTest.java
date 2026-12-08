package com.deeme.types.suppliers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import eu.darkbot.api.game.items.SelectableItem;
import eu.darkbot.api.game.stats.Stats.BootyKey;

class ItemIdSuppliersTest {

    @Test
    void laserOptionsContainEveryLaserId() {
        List<String> options = new LaserSupplier().options();

        assertEquals(SelectableItem.Laser.values().length, options.size());
        for (SelectableItem.Laser laser : SelectableItem.Laser.values()) {
            assertTrue(options.contains(laser.getId()));
        }
        assertFalse(new LaserSupplier().options().isEmpty());
    }

    @Test
    void laserTextResolvesTheIdToTheConstantName() {
        LaserSupplier supplier = new LaserSupplier();
        SelectableItem.Laser laser = SelectableItem.Laser.RCB_140;

        assertEquals(laser.name(), supplier.getText(laser.getId()));
        assertEquals("unknown-id", supplier.getText("unknown-id"));
    }

    @Test
    void rocketLauncherOptionsContainEveryId() {
        List<String> options = new RocketLauncherSupplier().options();

        assertEquals(SelectableItem.RocketLauncher.values().length, options.size());
        for (SelectableItem.RocketLauncher launcher : SelectableItem.RocketLauncher.values()) {
            assertTrue(options.contains(launcher.getId()));
        }
    }

    @Test
    void rocketLauncherTextResolvesTheIdToTheConstantName() {
        RocketLauncherSupplier supplier = new RocketLauncherSupplier();
        SelectableItem.RocketLauncher launcher = SelectableItem.RocketLauncher.values()[0];

        assertEquals(launcher.name(), supplier.getText(launcher.getId()));
        assertEquals("whatever", supplier.getText("whatever"));
    }

    @Test
    void bootyKeyOptionsContainEveryKeyName() {
        List<String> options = new BootyKeySupplier().options();

        assertEquals(BootyKey.values().length, options.size());
        for (BootyKey key : BootyKey.values()) {
            assertTrue(options.contains(key.name()));
        }
    }

    @Test
    void bootyKeyTextIsTheKeyItself() {
        assertEquals("GREEN", new BootyKeySupplier().getText("GREEN"));
    }
}
