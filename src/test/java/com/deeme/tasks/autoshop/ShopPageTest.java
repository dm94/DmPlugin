package com.deeme.tasks.autoshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ShopPageTest {

    @Test
    void exposesTheInGamePageNames() {
        assertEquals("Ammo", ShopPage.AMMO.getName());
        assertEquals("Specials", ShopPage.SPECIALS.getName());
        assertEquals("Booster", ShopPage.BOOSTER.getName());
    }

    @Test
    void buildsTheDockTemplateOfEachPage() {
        assertEquals("internalDockAmmo", ShopPage.AMMO.getTpl());
        assertEquals("internalDockSpecials", ShopPage.SPECIALS.getTpl());
        assertEquals("internalDockBooster", ShopPage.BOOSTER.getTpl());
    }

    @Test
    void unknownCategoriesFallBackToTheAmmoPage() {
        assertEquals(ShopPage.AMMO, ShopPage.forCategory("laser"));
        assertEquals(ShopPage.AMMO, ShopPage.forCategory("something-else"));
        assertEquals(ShopPage.BOOSTER, ShopPage.forCategory("boosters"));
        assertEquals(ShopPage.SPECIALS, ShopPage.forCategory("specials"));
        assertNull(ShopPage.forCategory(""));
    }
}
