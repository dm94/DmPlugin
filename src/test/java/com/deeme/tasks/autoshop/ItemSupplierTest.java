package com.deeme.tasks.autoshop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ItemSupplierTest {

    private static final ItemSupplier SUPPLIER = new ItemSupplier(null);

    @Test
    void showsNoneForAMissingItem() {
        assertEquals("None", SUPPLIER.getText(null));
    }

    @Test
    void showsNoneForAnEmptyItem() {
        assertEquals("None", SUPPLIER.getText(new ShopItemData()));
    }

    @Test
    void showsOnlyTheNameWhenThereIsNoCategory() {
        ShopItemData item = new ShopItemData();
        item.itemId = "ID";
        item.name = "Display";

        assertEquals("Display", SUPPLIER.getText(item));
    }

    @Test
    void prefixesTheCategoryInUpperCase() {
        ShopItemData item = new ShopItemData();
        item.itemId = "ID";
        item.name = "Display";
        item.category = "booster";

        assertEquals("BOOSTER || Display", SUPPLIER.getText(item));
    }
}
