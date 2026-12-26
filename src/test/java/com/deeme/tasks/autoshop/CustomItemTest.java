package com.deeme.tasks.autoshop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CustomItemTest {

    @Test
    void exposesTheConfiguredValues() {
        CustomItem item = new CustomItem();
        item.name = "My item";
        item.category = "booster";
        item.creditsPrice = 100;
        item.uriPrice = 5;

        assertEquals("My item", item.getItemId());
        assertEquals("My item", item.getDisplayName());
        assertEquals("booster", item.getCategory());
        assertEquals(100.0, item.getCreditsPrice());
        assertEquals(5.0, item.getUridiumPrice());
    }

    @Test
    void startsEmpty() {
        CustomItem item = new CustomItem();

        assertEquals("", item.getItemId());
        assertEquals("", item.getDisplayName());
        assertEquals("", item.getCategory());
        assertEquals(0.0, item.getCreditsPrice());
        assertEquals(0.0, item.getUridiumPrice());
    }
}
