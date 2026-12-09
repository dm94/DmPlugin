package com.deeme.tasks.mcp.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.managers.InventoryAPI;

class InventoryResourceTest {

    private static InventoryAPI.Item item(String lootId, String name, double amount) {
        InventoryAPI.Item item = mock(InventoryAPI.Item.class);
        when(item.getLootId()).thenReturn(lootId);
        when(item.getName()).thenReturn(name);
        when(item.getAmount()).thenReturn(amount);
        return item;
    }

    @Test
    void listsTheItemsAndSkipsNullEntries() {
        InventoryAPI inventory = mock(InventoryAPI.class);
        doReturn(Arrays.asList(item("loot-1", "Laser", 3.5), null)).when(inventory).getItems(0);

        JsonObject json = JsonParser
                .parseString(new InventoryResource(inventory).read("mcp://inventory"))
                .getAsJsonObject();

        assertEquals(1, json.get("item_count").getAsInt());
        JsonArray items = json.getAsJsonArray("items");
        assertEquals(1, items.size());

        JsonObject entry = items.get(0).getAsJsonObject();
        assertEquals("loot-1", entry.get("loot_id").getAsString());
        assertEquals("Laser", entry.get("name").getAsString());
        assertEquals(3.5, entry.get("amount").getAsDouble());
    }

    @Test
    void readsTheWaitParameterFromTheUri() {
        InventoryAPI inventory = mock(InventoryAPI.class);
        when(inventory.getItems(250)).thenReturn(java.util.Collections.emptyList());

        JsonObject json = JsonParser
                .parseString(new InventoryResource(inventory).read("mcp://inventory?wait_ms=250"))
                .getAsJsonObject();

        verify(inventory).getItems(250);
        assertEquals(0, json.get("item_count").getAsInt());
    }

    @Test
    void fallsBackWhenTheWaitParameterIsNotANumber() {
        InventoryAPI inventory = mock(InventoryAPI.class);
        when(inventory.getItems(0)).thenReturn(java.util.Collections.emptyList());

        new InventoryResource(inventory).read("mcp://inventory?wait_ms=soon");

        verify(inventory).getItems(0);
    }

    @Test
    void describesItself() {
        InventoryResource resource = new InventoryResource(mock(InventoryAPI.class));

        assertEquals("mcp://inventory", resource.getUri());
        assertEquals("Inventory", resource.getName());
    }
}
