package com.deeme.types.suppliers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import eu.darkbot.api.game.items.Item;
import eu.darkbot.api.game.items.ItemFlag;
import eu.darkbot.api.game.items.SelectableItem;
import eu.darkbot.api.game.items.SelectableItem.Laser;
import eu.darkbot.api.managers.HeroItemsAPI;

class AmmoSupplierTest {

    private static HeroItemsAPI itemsWith(Map<Laser, Double> quantities) {
        HeroItemsAPI items = mock(HeroItemsAPI.class);
        when(items.getItem(any(SelectableItem.class), any(ItemFlag.class), any(ItemFlag.class),
                any(ItemFlag.class))).thenAnswer(invocation -> {
                    Laser laser = invocation.getArgument(0);
                    Double quantity = quantities.get(laser);
                    if (quantity == null) {
                        return Optional.empty();
                    }
                    Item item = mock(Item.class);
                    when(item.getQuantity()).thenReturn(quantity);
                    return Optional.of(item);
                });
        return items;
    }

    @Test
    void picksTheHighestDamageLaserWithEnoughAmmo() {
        Map<Laser, Double> quantities = new HashMap<>();
        quantities.put(Laser.RCB_140, 250.0);
        quantities.put(Laser.RSB_75, 900.0);

        assertEquals(Laser.RCB_140, new AmmoSupplier(itemsWith(quantities)).get());
    }

    @Test
    void skipsLasersWithLessThanTwoHundredUnits() {
        Map<Laser, Double> quantities = new HashMap<>();
        quantities.put(Laser.RCB_140, 199.0);
        quantities.put(Laser.RSB_75, 200.0);

        assertEquals(Laser.RSB_75, new AmmoSupplier(itemsWith(quantities)).get());
    }

    @Test
    void returnsNullWhenNoLaserIsUsable() {
        assertNull(new AmmoSupplier(itemsWith(new HashMap<>())).get());
    }

    @Test
    void reverseModePicksTheLowestDamageUsableLaser() {
        Map<Laser, Double> quantities = new HashMap<>();
        quantities.put(Laser.RCB_140, 250.0);
        quantities.put(Laser.LCB_10, 250.0);

        assertEquals(Laser.LCB_10, new AmmoSupplier(itemsWith(quantities)).getReverse());
    }

    @Test
    void reverseModeFallsBackToTheOnlyUsableLaser() {
        Map<Laser, Double> quantities = new HashMap<>();
        quantities.put(Laser.RCB_140, 250.0);

        assertEquals(Laser.RCB_140, new AmmoSupplier(itemsWith(quantities)).getReverse());
    }
}
