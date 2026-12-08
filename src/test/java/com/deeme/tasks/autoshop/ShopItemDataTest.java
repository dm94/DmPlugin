package com.deeme.tasks.autoshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShopItemDataTest {

    @Test
    void normalizesShopCurrencyNames() {
        assertEquals(ShopItemData.URIDIUM, ShopItemData.normalizeCurrency("real"));
        assertEquals(ShopItemData.URIDIUM, ShopItemData.normalizeCurrency("REAL"));
        assertEquals(ShopItemData.CREDITS, ShopItemData.normalizeCurrency("virtual"));
        assertEquals(ShopItemData.CREDITS, ShopItemData.normalizeCurrency("VIRTUAL"));
        assertEquals(ShopItemData.CREDITS, ShopItemData.normalizeCurrency("CREDITS"));
        assertEquals("other", ShopItemData.normalizeCurrency("Other"));
        assertEquals("", ShopItemData.normalizeCurrency(null));
    }

    @Test
    void pricesFallBackToTheListingCurrency() {
        ShopItemData creditsItem = new ShopItemData();
        creditsItem.price = 100;
        creditsItem.currency = ShopItemData.CREDITS;

        assertEquals(100.0, creditsItem.getCreditsPrice());
        assertEquals(0.0, creditsItem.getUridiumPrice());

        ShopItemData uridiumItem = new ShopItemData();
        uridiumItem.price = 30;
        uridiumItem.currency = ShopItemData.URIDIUM;

        assertEquals(0.0, uridiumItem.getCreditsPrice());
        assertEquals(30.0, uridiumItem.getUridiumPrice());
    }

    @Test
    void explicitCustomPricesWinOverTheListingPrice() {
        ShopItemData item = new ShopItemData();
        item.price = 1;
        item.currency = ShopItemData.CREDITS;
        item.creditsPrice = 500;
        item.uridiumPrice = 25;

        assertEquals(500.0, item.getCreditsPrice());
        assertEquals(25.0, item.getUridiumPrice());
    }

    @Test
    void buildsFromAShopItem() {
        ShopItem source = new ShopItem() {
            @Override
            public String getItemId() {
                return "BOOSTER_1";
            }

            @Override
            public String getCategory() {
                return "Booster";
            }

            @Override
            public double getCreditsPrice() {
                return 0;
            }

            @Override
            public double getUridiumPrice() {
                return 40;
            }

            @Override
            public String getDisplayName() {
                return null;
            }
        };

        ShopItemData item = new ShopItemData(source);

        assertEquals("BOOSTER_1", item.itemId);
        assertEquals("BOOSTER_1", item.getDisplayName());
        assertEquals(ShopPage.BOOSTER, item.page);
        assertEquals(40.0, item.price);
        assertEquals(ShopItemData.URIDIUM, item.currency);
        assertEquals(40.0, item.getUridiumPrice());
        assertEquals(0.0, item.getCreditsPrice());
    }

    @Test
    void copyKeepsEveryField() {
        ShopItemData source = new ShopItemData();
        source.itemId = "id";
        source.name = "name";
        source.category = "ammo";
        source.page = ShopPage.AMMO;
        source.price = 7;
        source.currency = ShopItemData.CREDITS;
        source.maxAmount = 3;
        source.dailyLimit = 2;

        ShopItemData copy = new ShopItemData(source);

        assertEquals(source.itemId, copy.itemId);
        assertEquals(source.name, copy.name);
        assertEquals(source.category, copy.category);
        assertEquals(source.page, copy.page);
        assertEquals(source.price, copy.price);
        assertEquals(source.currency, copy.currency);
        assertEquals(source.maxAmount, copy.maxAmount);
        assertEquals(source.dailyLimit, copy.dailyLimit);
    }

    @Test
    void identityIsTheItemId() {
        ShopItemData first = new ShopItemData();
        first.itemId = "same";
        first.name = "First";
        ShopItemData second = new ShopItemData();
        second.itemId = "same";
        second.name = "Second";
        ShopItemData other = new ShopItemData();
        other.itemId = "other";

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, other);
        assertNotEquals(first, null);
    }

    @Test
    void emptyItemHasNoIdAndFallsBackToItForDisplay() {
        ShopItemData item = new ShopItemData();
        assertTrue(item.isEmpty());

        item.itemId = "LASER_1";
        assertFalse(item.isEmpty());
        assertEquals("LASER_1", item.getDisplayName());

        item.name = "Laser";
        assertEquals("Laser", item.getDisplayName());
    }

    @Test
    void mapsCategoriesToShopPages() {
        assertEquals(ShopPage.BOOSTER, ShopPage.forCategory("booster"));
        assertEquals(ShopPage.BOOSTER, ShopPage.forCategory(" Boosters "));
        assertEquals(ShopPage.SPECIALS, ShopPage.forCategory("special"));
        assertEquals(ShopPage.SPECIALS, ShopPage.forCategory("petgear"));
        assertEquals(ShopPage.AMMO, ShopPage.forCategory("laser"));
        assertNull(ShopPage.forCategory(null));
        assertNull(ShopPage.forCategory("   "));
    }
}
