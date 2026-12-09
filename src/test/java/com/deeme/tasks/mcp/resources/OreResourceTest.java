package com.deeme.tasks.mcp.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.managers.OreAPI;

class OreResourceTest {

    private static JsonObject read(OreAPI ores) {
        return JsonParser.parseString(new OreResource(ores).read("mcp://ores")).getAsJsonObject();
    }

    @Test
    void listsEveryOreWithItsAmount() {
        OreAPI ores = mock(OreAPI.class);
        when(ores.canSellOres()).thenReturn(true);
        when(ores.getAmount(any())).thenReturn(12);
        when(ores.getUpgrade(any())).thenReturn(null);

        JsonObject json = read(ores);

        assertTrue(json.get("can_sell_ores").getAsBoolean());

        JsonArray list = json.getAsJsonArray("ores");
        assertEquals(OreAPI.Ore.values().length, list.size());
        JsonObject prometium = list.get(0).getAsJsonObject();
        assertEquals("prometium", prometium.get("ore").getAsString());
        assertEquals(12, prometium.get("amount").getAsInt());
        assertFalse(prometium.get("upgradable").getAsBoolean());
        assertTrue(prometium.get("sellable").getAsBoolean());
    }

    @Test
    void listsEveryUpgradeSlotKeepingEmptyOnes() {
        OreAPI ores = mock(OreAPI.class);
        when(ores.getUpgrade(any())).thenReturn(null);

        JsonArray upgrades = read(ores).getAsJsonArray("upgrades");

        assertEquals(OreAPI.UpgradeSlot.values().length, upgrades.size());
        JsonObject first = upgrades.get(0).getAsJsonObject();
        assertEquals("LASERS", first.get("slot").getAsString());
        assertFalse(first.has("ore"));
        assertFalse(first.has("amount"));
    }

    @Test
    void exposesTheOreAndAmountOfAnUpgrade() {
        OreAPI ores = mock(OreAPI.class);
        OreAPI.Upgrade upgrade = mock(OreAPI.Upgrade.class);
        when(upgrade.getOre()).thenReturn(OreAPI.Ore.PROMETIUM);
        when(upgrade.getAmount()).thenReturn(500);
        when(ores.getUpgrade(any())).thenReturn(upgrade);

        JsonObject first = read(ores).getAsJsonArray("upgrades").get(0).getAsJsonObject();

        assertEquals("prometium", first.get("ore").getAsString());
        assertEquals(500, first.get("amount").getAsInt());
    }
}
