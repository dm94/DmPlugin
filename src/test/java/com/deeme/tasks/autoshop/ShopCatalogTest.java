package com.deeme.tasks.autoshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import eu.darkbot.api.managers.BackpageAPI;

class ShopCatalogTest {

    private BackpageAPI backpage;
    private String sessionKey;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() throws Exception {
        backpage = mock(BackpageAPI.class);
        when(backpage.isInstanceValid()).thenReturn(true);
        URI uri = URI.create("http://game/shop");
        when(backpage.getInstanceURI()).thenReturn(uri);
        when(backpage.getUserId()).thenReturn(42);
        sessionKey = 42 + "|" + uri;

        Field sessionsField = ShopCatalog.class.getDeclaredField("SESSIONS");
        sessionsField.setAccessible(true);
        ((Map<String, Object>) sessionsField.get(null)).clear();
    }

    private static ShopItemData item(String id) {
        ShopItemData item = new ShopItemData();
        item.itemId = id;
        item.name = "Item " + id;
        item.category = "ammo";
        return item;
    }

    @SuppressWarnings("unchecked")
    private void seed(Map<ShopPage, CachedShopPage> pages) throws Exception {
        Field sessionsField = ShopCatalog.class.getDeclaredField("SESSIONS");
        sessionsField.setAccessible(true);
        Map<String, Object> sessions = (Map<String, Object>) sessionsField.get(null);

        Class<?> stateType = Class.forName("com.deeme.tasks.autoshop.ShopCatalog$SessionState");
        Constructor<?> constructor = stateType.getDeclaredConstructor();
        constructor.setAccessible(true);
        Object state = constructor.newInstance();

        Field pagesField = stateType.getDeclaredField("pages");
        pagesField.setAccessible(true);
        EnumMap<ShopPage, CachedShopPage> copy = new EnumMap<>(ShopPage.class);
        copy.putAll(pages);
        pagesField.set(state, Collections.unmodifiableMap(copy));

        // The constructor is bypassed by the reflection call above only in tests,
        // so the refresh flag must exist before any refresh is requested.
        Field refreshingField = stateType.getDeclaredField("refreshing");
        refreshingField.setAccessible(true);
        refreshingField.set(state, new java.util.concurrent.atomic.AtomicBoolean());

        sessions.put(sessionKey, state);
    }

    @Test
    void returnsNoItemsWithoutAValidSession() {
        assertTrue(ShopCatalog.items(null).isEmpty());
        assertNull(ShopCatalog.cached(null, "A"));
    }

    @Test
    void returnsNoItemsWhenTheInstanceIsNotValid() {
        when(backpage.isInstanceValid()).thenReturn(false);

        assertTrue(ShopCatalog.items(backpage).isEmpty());
        assertNull(ShopCatalog.cached(backpage, "A"));
    }

    @Test
    void listsTheItemsOfEveryLoadedPage() throws Exception {
        Map<ShopPage, CachedShopPage> pages = new EnumMap<>(ShopPage.class);
        pages.put(ShopPage.AMMO, new CachedShopPage(ShopPage.AMMO,
                Arrays.asList(item("A"), item("B")), System.currentTimeMillis(), true));
        seed(pages);

        List<ShopItemData> items = ShopCatalog.items(backpage);

        assertEquals(2, items.size());
        assertEquals("A", items.get(0).itemId);
        assertEquals("B", items.get(1).itemId);
    }

    @Test
    void sortsTheItemsByCategoryThenName() throws Exception {
        ShopItemData booster = item("C");
        booster.category = "booster";
        booster.name = "A booster";
        Map<ShopPage, CachedShopPage> pages = new EnumMap<>(ShopPage.class);
        pages.put(ShopPage.AMMO, new CachedShopPage(ShopPage.AMMO,
                Collections.singletonList(item("B")), System.currentTimeMillis(), true));
        pages.put(ShopPage.BOOSTER, new CachedShopPage(ShopPage.BOOSTER,
                Collections.singletonList(booster), System.currentTimeMillis(), true));
        seed(pages);

        List<ShopItemData> items = ShopCatalog.items(backpage);

        assertEquals("B", items.get(0).itemId);
        assertEquals("C", items.get(1).itemId);
    }

    @Test
    void findsACachedItem() throws Exception {
        Map<ShopPage, CachedShopPage> pages = new EnumMap<>(ShopPage.class);
        pages.put(ShopPage.AMMO, new CachedShopPage(ShopPage.AMMO,
                Collections.singletonList(item("A")), System.currentTimeMillis(), true));
        seed(pages);

        assertNotNull(ShopCatalog.cached(backpage, "A"));
        assertNull(ShopCatalog.cached(backpage, "Z"));
    }

    @Test
    void resolveIgnoresEmptyItems() {
        assertNull(ShopCatalog.resolve(backpage, null));
        assertNull(ShopCatalog.resolve(backpage, new ShopItemData()));
    }

    @Test
    void resolveKeepsTheItemWhenThePageWasNotRead() {
        ShopItemData data = item("A");
        data.page = ShopPage.AMMO;

        ShopItemData result = ShopCatalog.resolve(backpage, data);

        assertNotNull(result);
        assertEquals("A", result.itemId);
    }

    @Test
    void resolveUsesTheItemFoundOnItsPage() throws Exception {
        ShopItemData found = item("A");
        found.price = 99;
        Map<ShopPage, CachedShopPage> pages = new EnumMap<>(ShopPage.class);
        pages.put(ShopPage.AMMO, new CachedShopPage(ShopPage.AMMO,
                Collections.singletonList(found), System.currentTimeMillis(), true));
        seed(pages);

        ShopItemData data = item("A");
        data.page = ShopPage.AMMO;
        ShopItemData result = ShopCatalog.resolve(backpage, data);

        assertNotNull(result);
        assertEquals(99, result.price);
    }

    @Test
    void resolveFindsTheItemOnAnotherPage() throws Exception {
        Map<ShopPage, CachedShopPage> pages = new EnumMap<>(ShopPage.class);
        pages.put(ShopPage.AMMO, new CachedShopPage(ShopPage.AMMO,
                Collections.singletonList(item("B")), System.currentTimeMillis(), true));
        pages.put(ShopPage.SPECIALS, new CachedShopPage(ShopPage.SPECIALS,
                Collections.singletonList(item("A")), System.currentTimeMillis(), true));
        seed(pages);

        ShopItemData data = item("A");
        data.page = ShopPage.AMMO;
        ShopItemData result = ShopCatalog.resolve(backpage, data);

        assertNotNull(result);
        assertEquals("A", result.itemId);
    }

    @Test
    void resolveReturnsNullWhenTheLoadedPageDoesNotOfferTheItem() throws Exception {
        Map<ShopPage, CachedShopPage> pages = new EnumMap<>(ShopPage.class);
        pages.put(ShopPage.AMMO, new CachedShopPage(ShopPage.AMMO,
                Collections.singletonList(item("B")), System.currentTimeMillis(), true));
        seed(pages);

        ShopItemData data = item("A");
        data.page = ShopPage.AMMO;

        assertNull(ShopCatalog.resolve(backpage, data));
    }

    @Test
    void resolveSearchesEveryPageForAnUnknownCategory() throws Exception {
        Map<ShopPage, CachedShopPage> pages = new EnumMap<>(ShopPage.class);
        pages.put(ShopPage.SPECIALS, new CachedShopPage(ShopPage.SPECIALS,
                Collections.singletonList(item("A")), System.currentTimeMillis(), true));
        seed(pages);

        ShopItemData data = item("A");
        data.page = null;
        data.category = "";

        ShopItemData result = ShopCatalog.resolve(backpage, data);

        assertNotNull(result);
        assertEquals("A", result.itemId);
    }

    @Test
    void resolveKeepsTheItemWhenThePageFailed() throws Exception {
        Map<ShopPage, CachedShopPage> pages = new EnumMap<>(ShopPage.class);
        pages.put(ShopPage.AMMO, CachedShopPage.failed(ShopPage.AMMO, null));
        seed(pages);

        ShopItemData data = item("A");
        data.page = ShopPage.AMMO;

        ShopItemData result = ShopCatalog.resolve(backpage, data);

        assertNotNull(result);
        assertEquals("A", result.itemId);
    }

    @Test
    void requestRefreshDoesNothingWithoutASession() {
        when(backpage.isInstanceValid()).thenReturn(false);

        ShopCatalog.requestRefresh(null);
        ShopCatalog.requestRefresh(backpage);
    }

    @Test
    void requestRefreshDoesNothingWhenEveryPageIsFresh() throws Exception {
        Map<ShopPage, CachedShopPage> pages = new EnumMap<>(ShopPage.class);
        for (ShopPage page : ShopPage.values()) {
            pages.put(page, new CachedShopPage(page, new ArrayList<>(), System.currentTimeMillis(), true));
        }
        seed(pages);

        ShopCatalog.requestRefresh(backpage);

        assertTrue(ShopCatalog.items(backpage).isEmpty());
    }

    @Test
    void sessionsAreSeparateForEachUser() throws Exception {
        Map<ShopPage, CachedShopPage> pages = new EnumMap<>(ShopPage.class);
        pages.put(ShopPage.AMMO, new CachedShopPage(ShopPage.AMMO,
                Collections.singletonList(item("A")), System.currentTimeMillis(), true));
        seed(pages);

        BackpageAPI other = mock(BackpageAPI.class);
        when(other.isInstanceValid()).thenReturn(true);
        when(other.getInstanceURI()).thenReturn(URI.create("http://other/shop"));
        when(other.getUserId()).thenReturn(7);

        assertTrue(ShopCatalog.items(other).isEmpty());
        assertEquals(1, ShopCatalog.items(backpage).size());
    }
}
