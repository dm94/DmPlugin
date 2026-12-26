package com.deeme.tasks.autoshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

class CachedShopPageTest {

    private static final long MINUTE = 60_000L;

    private static ShopItemData item(String id) {
        ShopItemData item = new ShopItemData();
        item.itemId = id;
        return item;
    }

    @Test
    void findsItemsByTheirId() {
        List<ShopItemData> items = Arrays.asList(item("A"), item("B"));
        CachedShopPage page = new CachedShopPage(ShopPage.AMMO, items, System.currentTimeMillis(), true);

        assertSame(items.get(0), page.find("A"));
        assertSame(items.get(1), page.find("B"));
        assertNull(page.find("C"));
        assertNull(page.find(null));
    }

    @Test
    void keepsThePageAndItsItems() {
        List<ShopItemData> items = Collections.singletonList(item("A"));
        CachedShopPage page = new CachedShopPage(ShopPage.BOOSTER, items, 123L, true);

        assertEquals(ShopPage.BOOSTER, page.getPage());
        assertEquals(items, page.getItems());
        assertEquals(123L, page.getFetchedAt());
        assertTrue(page.isLoaded());
    }

    @Test
    void missingItemsBecomeAnEmptyList() {
        CachedShopPage page = new CachedShopPage(ShopPage.SPECIALS, null, System.currentTimeMillis(), true);

        assertTrue(page.getItems().isEmpty());
        assertNull(page.find("A"));
    }

    @Test
    void loadedPagesAreFreshForFiveMinutes() {
        long now = System.currentTimeMillis();

        assertTrue(new CachedShopPage(ShopPage.AMMO, null, now - MINUTE, true).isFresh());
        assertFalse(new CachedShopPage(ShopPage.AMMO, null, now - 10 * MINUTE, true).isFresh());
    }

    @Test
    void failedPagesAreRetriedSooner() {
        long now = System.currentTimeMillis();

        assertTrue(new CachedShopPage(ShopPage.AMMO, null, now - MINUTE / 2, false).isFresh());
        assertFalse(new CachedShopPage(ShopPage.AMMO, null, now - 2 * MINUTE, false).isFresh());
    }

    @Test
    void failedRequestsKeepTheLastKnownItems() {
        List<ShopItemData> items = Collections.singletonList(item("A"));
        CachedShopPage previous = new CachedShopPage(ShopPage.AMMO, items, 1L, true);

        CachedShopPage failed = CachedShopPage.failed(ShopPage.AMMO, previous);

        assertEquals(ShopPage.AMMO, failed.getPage());
        assertEquals(items, failed.getItems());
        assertFalse(failed.isLoaded());
        assertSame(items.get(0), failed.find("A"));
    }

    @Test
    void failedRequestWithoutHistoryHasNoItems() {
        CachedShopPage failed = CachedShopPage.failed(ShopPage.AMMO, null);

        assertTrue(failed.getItems().isEmpty());
        assertFalse(failed.isLoaded());
        assertNull(failed.find("A"));
    }
}
