package com.deeme.tasks.autoshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CustomBuyItemTest {

    @Test
    void startsDisabledWithItsQuantityCondition() {
        CustomBuyItem item = new CustomBuyItem();

        assertFalse(item.isEnabled());
        assertEquals(20, item.getTimeToCheck());
        assertEquals(1, item.getQuantity());
        assertEquals(0L, item.getNextCheck());
        assertNotNull(item.getQuantityCondition());
        assertSame(item.quantityCondition, item.getQuantityCondition());
    }

    @Test
    void wrapsTheCustomItemAsTheShopItem() {
        CustomBuyItem item = new CustomBuyItem();
        item.customItem.name = "Custom";

        assertSame(item.customItem, item.getShopItem());
        assertEquals("Custom", item.getShopItem().getDisplayName());
    }

    @Test
    void storesTheNextCheckTimeAndCondition() {
        CustomBuyItem item = new CustomBuyItem();
        item.setNextCheck(99L);
        item.enable = true;

        assertEquals(99L, item.getNextCheck());
        assertTrue(item.isEnabled());
        assertEquals(null, item.getCondition());
    }
}
