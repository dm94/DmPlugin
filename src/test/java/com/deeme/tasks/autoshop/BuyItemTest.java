package com.deeme.tasks.autoshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BuyItemTest {

    @Test
    void startsDisabledWithSensibleDefaults() {
        BuyItem item = new BuyItem();

        assertFalse(item.isEnabled());
        assertEquals(20, item.getTimeToCheck());
        assertEquals(1, item.getQuantity());
        assertEquals(0L, item.getNextCheck());
        assertNull(item.getShopItem());
        assertNull(item.getCondition());
        assertNotNull(item.getQuantityCondition());
        assertSame(item.quantityCondition, item.getQuantityCondition());
    }

    @Test
    void storesTheNextCheckTime() {
        BuyItem item = new BuyItem();
        item.setNextCheck(1234L);

        assertEquals(1234L, item.getNextCheck());
        item.enable = true;
        item.quantity = 5;
        assertTrue(item.isEnabled());
        assertEquals(5, item.getQuantity());
    }

    @Test
    void migrationDoesNothingWithoutALegacyItem() {
        BuyItem item = new BuyItem();

        item.migrateLegacyItem(null);

        assertNull(item.item);
    }

    @Test
    void migrationIgnoresBlankLegacyItems() {
        BuyItem item = new BuyItem();
        item.itemToBuy = "   ";

        item.migrateLegacyItem(null);

        assertNull(item.item);
        assertNull(item.itemToBuy);
    }

    @Test
    void migrationKeepsAnAlreadySelectedItem() {
        BuyItem item = new BuyItem();
        item.itemToBuy = "LEGACY";
        item.item = new ShopItemData();
        item.item.itemId = "SELECTED";

        item.migrateLegacyItem(null);

        assertEquals("SELECTED", item.item.itemId);
        assertNull(item.itemToBuy);
    }

    @Test
    void migrationUsesTheKnownShopDataWhenTheIdsMatch() {
        BuyItem item = new BuyItem();
        item.itemToBuy = " LASER_1 ";
        ShopItemData known = new ShopItemData();
        known.itemId = "LASER_1";
        known.name = "Laser";

        item.migrateLegacyItem(known);

        assertSame(known, item.item);
        assertEquals("Laser", item.item.getDisplayName());
        assertNull(item.itemToBuy);
    }

    @Test
    void migrationBuildsTheSelectionWhenTheShopDataIsUnknown() {
        BuyItem item = new BuyItem();
        item.itemToBuy = "BOOSTER_1";

        item.migrateLegacyItem(null);

        assertNotNull(item.item);
        assertEquals("BOOSTER_1", item.item.itemId);
    }

    @Test
    void migrationIgnoresKnownDataOfADifferentItem() {
        BuyItem item = new BuyItem();
        item.itemToBuy = "BOOSTER_1";
        ShopItemData known = new ShopItemData();
        known.itemId = "OTHER";

        item.migrateLegacyItem(known);

        assertNotNull(item.item);
        assertEquals("BOOSTER_1", item.item.itemId);
    }
}
