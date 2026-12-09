package com.deeme.tasks.autoshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.Test;

class ShopPageParserTest {

    private static String pageWith(String itemData) {
        return "<html><script>Shop.Parameters = {\"itemData\": " + itemData + "};</script></html>";
    }

    @Test
    void parsesAndSortsItemsByCategoryThenName() {
        String itemData = "{\"laser1\":{\"code\":\"LF3\",\"category\":\"laser\",\"price\":150,"
                + "\"currency\":\"virtual\",\"maxAmount\":10,\"dailyLimitRemaining\":5},"
                + "\"booster1\":{\"code\":\"BOOST\",\"category\":\"booster\",\"price\":10,"
                + "\"currency\":\"real\"}}";

        List<ShopItemData> items = ShopPageParser.parse(pageWith(itemData), ShopPage.AMMO);

        assertNotNull(items);
        assertEquals(2, items.size());

        ShopItemData booster = items.get(0);
        assertEquals("BOOST", booster.name);
        assertEquals("booster", booster.category);
        assertEquals(ShopPage.AMMO, booster.page);
        assertEquals(10.0, booster.price);
        assertEquals("uridium", booster.currency);
        assertEquals(0, booster.maxAmount);
        assertEquals(-1, booster.dailyLimit);

        ShopItemData laser = items.get(1);
        assertEquals("laser1", laser.itemId);
        assertEquals("LF3", laser.name);
        assertEquals("credits", laser.currency);
        assertEquals(150.0, laser.price);
        assertEquals(10, laser.maxAmount);
        assertEquals(5, laser.dailyLimit);
    }

    @Test
    void skipsRealMoneyItemsAndIncompleteEntries() {
        String itemData = "{\"paid\":{\"code\":\"P\",\"category\":\"special\",\"price\":5,"
                + "\"isPaymentItem\":true},"
                + "\"noCategory\":{\"code\":\"N\",\"price\":5},"
                + "\"noPrice\":{\"code\":\"X\",\"category\":\"ammo\"},"
                + "\"ok\":{\"category\":\"ammo\",\"price\":1}}";

        List<ShopItemData> items = ShopPageParser.parse(pageWith(itemData), ShopPage.SPECIALS);

        assertNotNull(items);
        assertEquals(1, items.size());
        assertEquals("ok", items.get(0).itemId);
        assertEquals("ok", items.get(0).name);
        assertEquals(0, items.get(0).maxAmount);
        assertEquals(-1, items.get(0).dailyLimit);
    }

    @Test
    void ignoresBracesInsideStringValues() {
        String itemData = "{\"item\":{\"code\":\"a}b\",\"category\":\"ammo\",\"price\":2}}";

        List<ShopItemData> items = ShopPageParser.parse(pageWith(itemData), ShopPage.AMMO);

        assertNotNull(items);
        assertEquals(1, items.size());
        assertEquals("a}b", items.get(0).name);
    }

    @Test
    void returnsNullWhenThePageHasNoShopData() {
        assertNull(ShopPageParser.parse(null, ShopPage.AMMO));
        assertNull(ShopPageParser.parse("<html>nothing here</html>", ShopPage.AMMO));
        assertNull(ShopPageParser.parse("Shop.Parameters = {not json", ShopPage.AMMO));
        assertNull(ShopPageParser.parse("Shop.Parameters = {\"other\":{}}]", ShopPage.AMMO));
    }
}
