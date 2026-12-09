package com.deeme.types;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.deeme.types.config.ExtraKeyConditionsKey;
import com.deeme.types.config.ExtraKeyConditionsSelectable;

import eu.darkbot.api.PluginAPI;
import eu.darkbot.api.config.types.Condition;
import eu.darkbot.api.game.items.Item;
import eu.darkbot.api.game.items.ItemFlag;
import eu.darkbot.api.game.items.ItemUseResult;
import eu.darkbot.api.game.items.SelectableItem;
import eu.darkbot.api.game.items.SelectableItem.Rocket;
import eu.darkbot.api.managers.HeroItemsAPI;

class ConditionsManagementTest {

    private static ConditionsManagement manager(PluginAPI api, HeroItemsAPI items) {
        return new ConditionsManagement(api, items);
    }

    private static void useItemReturns(HeroItemsAPI items, ItemUseResult result) {
        when(items.useItem(any(SelectableItem.class), anyDouble(),
                any(ItemFlag.class), any(ItemFlag.class), any(ItemFlag.class), any(ItemFlag.class)))
                .thenReturn(result);
    }

    @Test
    void doesNothingWithoutAnItem() {
        HeroItemsAPI items = mock(HeroItemsAPI.class);

        assertFalse(manager(mock(PluginAPI.class), items).useSelectableReadyWhenReady(null));
        verify(items, never()).useItem(any(), anyDouble(), any(ItemFlag.class));
    }

    @Test
    void usesAnItemThatCanBeUsed() {
        HeroItemsAPI items = mock(HeroItemsAPI.class);
        SelectableItem selectable = mock(SelectableItem.class);
        useItemReturns(items, ItemUseResult.SUCCESS);

        assertTrue(manager(mock(PluginAPI.class), items).useSelectableReadyWhenReady(selectable));
    }

    @Test
    void reportsAFailedUse() {
        HeroItemsAPI items = mock(HeroItemsAPI.class);
        SelectableItem selectable = mock(SelectableItem.class);
        useItemReturns(items, ItemUseResult.NOT_READY);

        assertFalse(manager(mock(PluginAPI.class), items).useSelectableReadyWhenReady(selectable));
    }

    @Test
    void usesTheItemWhenThereIsNoCondition() {
        HeroItemsAPI items = mock(HeroItemsAPI.class);
        SelectableItem selectable = mock(SelectableItem.class);
        useItemReturns(items, ItemUseResult.SUCCESS);

        assertTrue(manager(mock(PluginAPI.class), items).useKeyWithConditions((Condition) null, selectable));
    }

    @Test
    void respectsTheCondition() {
        PluginAPI api = mock(PluginAPI.class);
        HeroItemsAPI items = mock(HeroItemsAPI.class);
        SelectableItem selectable = mock(SelectableItem.class);
        Condition condition = mock(Condition.class);
        when(condition.get(api)).thenReturn(Condition.Result.ALLOW);
        useItemReturns(items, ItemUseResult.SUCCESS);

        assertTrue(manager(api, items).useKeyWithConditions(condition, selectable));
    }

    @Test
    void doesNotUseTheItemWhenTheConditionDeniesIt() {
        PluginAPI api = mock(PluginAPI.class);
        HeroItemsAPI items = mock(HeroItemsAPI.class);
        SelectableItem selectable = mock(SelectableItem.class);
        Condition denied = mock(Condition.class);
        when(denied.get(api)).thenReturn(Condition.Result.DENY);
        useItemReturns(items, ItemUseResult.SUCCESS);

        assertFalse(manager(api, items).useKeyWithConditions(denied, selectable));
        verify(items, never()).useItem(any(), anyDouble(), any(ItemFlag.class));
    }

    @Test
    void doesNotUseAMissingItemEvenIfTheConditionAllowsIt() {
        PluginAPI api = mock(PluginAPI.class);
        HeroItemsAPI items = mock(HeroItemsAPI.class);

        assertFalse(manager(api, items).useKeyWithConditions((Condition) null, null));
    }

    @Test
    void ignoresDisabledSelectableEntries() {
        HeroItemsAPI items = mock(HeroItemsAPI.class);
        ExtraKeyConditionsSelectable extra = new ExtraKeyConditionsSelectable();
        extra.enable = false;
        extra.item = Rocket.R_310.getId();

        assertFalse(manager(mock(PluginAPI.class), items).useKeyWithConditions(extra));
        verify(items, never()).useItem(any(), anyDouble(), any(ItemFlag.class));
    }

    @Test
    void ignoresSelectableEntriesWhoseItemIsUnknown() {
        HeroItemsAPI items = mock(HeroItemsAPI.class);
        ExtraKeyConditionsSelectable extra = new ExtraKeyConditionsSelectable();
        extra.enable = true;
        extra.item = "___this_item_does_not_exist___";

        assertFalse(manager(mock(PluginAPI.class), items).useKeyWithConditions(extra));
    }

    @Test
    void ignoresDisabledKeyEntries() {
        HeroItemsAPI items = mock(HeroItemsAPI.class);
        when(items.getItem(Character.valueOf('A'))).thenReturn(mock(Item.class));

        ExtraKeyConditionsKey extra = new ExtraKeyConditionsKey();
        extra.enable = false;
        extra.Key = Character.valueOf('A');

        assertFalse(manager(mock(PluginAPI.class), items).useKeyWithConditions(extra));
        verify(items, never()).useItem(any(), anyDouble(), any(ItemFlag.class));
    }

    @Test
    void usesTheKeyOfEnabledKeyEntries() {
        PluginAPI api = mock(PluginAPI.class);
        HeroItemsAPI items = mock(HeroItemsAPI.class);
        Item item = mock(Item.class);
        when(items.getItem(Character.valueOf('A'))).thenReturn(item);
        useItemReturns(items, ItemUseResult.SUCCESS);

        ExtraKeyConditionsKey extra = new ExtraKeyConditionsKey();
        extra.enable = true;
        extra.Key = Character.valueOf('A');

        assertTrue(manager(api, items).useKeyWithConditions(extra));
        verify(items).getItem(eq(Character.valueOf('A')));
    }
}
