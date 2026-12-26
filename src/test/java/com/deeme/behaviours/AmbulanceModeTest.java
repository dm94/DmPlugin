package com.deeme.behaviours;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.deeme.behaviours.ambulance.AmbulanceConfig;
import com.deeme.testutil.ReflectionSupport;
import com.deeme.types.ConditionsManagement;

import eu.darkbot.api.extensions.Module;
import eu.darkbot.api.game.group.GroupMember;
import eu.darkbot.api.game.items.Item;
import eu.darkbot.api.game.items.ItemFlag;
import eu.darkbot.api.game.items.SelectableItem.Ability;
import eu.darkbot.api.game.other.GameMap;
import eu.darkbot.api.managers.BotAPI;
import eu.darkbot.api.managers.GroupAPI;
import eu.darkbot.api.managers.HeroAPI;
import eu.darkbot.api.managers.HeroItemsAPI;

class AmbulanceModeTest {

    private AmbulanceMode behaviour;
    private HeroAPI hero;
    private GroupAPI group;
    private BotAPI bot;
    private HeroItemsAPI items;
    private ConditionsManagement conditions;
    private AmbulanceConfig config;

    @BeforeEach
    void setUp() {
        behaviour = ReflectionSupport.newInstance(AmbulanceMode.class);
        hero = mock(HeroAPI.class);
        group = mock(GroupAPI.class);
        bot = mock(BotAPI.class);
        items = mock(HeroItemsAPI.class);
        conditions = mock(ConditionsManagement.class);
        config = new AmbulanceConfig();

        ReflectionSupport.set(behaviour, "heroapi", hero);
        ReflectionSupport.set(behaviour, "group", group);
        ReflectionSupport.set(behaviour, "botApi", bot);
        ReflectionSupport.set(behaviour, "items", items);
        ReflectionSupport.set(behaviour, "conditionsManagement", conditions);
        ReflectionSupport.set(behaviour, "config", config);
    }

    private static GroupMember member(int id, int mapId, boolean attacked, int hp, double hpPercent,
            int maxShield, double shieldPercent) {
        GroupMember member = mock(GroupMember.class);
        eu.darkbot.api.game.group.MemberInfo info = mock(eu.darkbot.api.game.group.MemberInfo.class);
        when(info.getHp()).thenReturn(hp);
        when(info.hpPercent()).thenReturn(hpPercent);
        when(info.getMaxShield()).thenReturn(maxShield);
        when(info.shieldPercent()).thenReturn(shieldPercent);
        when(member.getId()).thenReturn(id);
        when(member.getMapId()).thenReturn(mapId);
        when(member.isAttacked()).thenReturn(attacked);
        when(member.isDead()).thenReturn(false);
        when(member.getMemberInfo()).thenReturn(info);
        return member;
    }

    private void heroMap(int id) {
        GameMap map = mock(GameMap.class);
        when(map.getId()).thenReturn(id);
        when(hero.getMap()).thenReturn(map);
    }

    @Test
    void shieldAbilityNeedsTheItem() {
        Item item = mock(Item.class);
        doReturn(Optional.of(item)).when(items).getItem(Ability.AEGIS_SHIELD_REPAIR,
                ItemFlag.USABLE, ItemFlag.READY, ItemFlag.AVAILABLE);

        assertEquals(Ability.AEGIS_SHIELD_REPAIR, behaviour.getShieldAbility());
    }

    @Test
    void shieldAbilityIsNullWithoutTheItem() {
        doReturn(Optional.empty()).when(items).getItem(Ability.AEGIS_SHIELD_REPAIR,
                ItemFlag.USABLE, ItemFlag.READY, ItemFlag.AVAILABLE);

        assertNull(behaviour.getShieldAbility());
    }

    @Test
    void healthAbilityPrefersTheHpRepair() {
        Item item = mock(Item.class);
        doReturn(Optional.of(item)).when(items).getItem(Ability.AEGIS_HP_REPAIR,
                ItemFlag.USABLE, ItemFlag.READY, ItemFlag.AVAILABLE);

        assertEquals(Ability.AEGIS_HP_REPAIR, behaviour.getHealthAbility());
    }

    @Test
    void healthAbilityFallsBackToTheRepairPod() {
        doReturn(Optional.empty()).when(items).getItem(Ability.AEGIS_HP_REPAIR,
                ItemFlag.USABLE, ItemFlag.READY, ItemFlag.AVAILABLE);
        doReturn(Optional.of(mock(Item.class))).when(items).getItem(Ability.AEGIS_REPAIR_POD,
                ItemFlag.USABLE, ItemFlag.READY, ItemFlag.AVAILABLE);

        assertEquals(Ability.AEGIS_REPAIR_POD, behaviour.getHealthAbility());
    }

    @Test
    void healthAbilityFallsBackToSolace() {
        doReturn(Optional.empty()).when(items).getItem(any(Ability.class),
                any(ItemFlag.class), any(ItemFlag.class), any(ItemFlag.class));
        when(conditions.useSelectableReadyWhenReady(Ability.SOLACE)).thenReturn(true);

        assertNull(behaviour.getHealthAbility());
        verify(conditions).useSelectableReadyWhenReady(Ability.SOLACE);
        verify(conditions, never())
                .useSelectableReadyWhenReady(Ability.SOLACE_PLUS_NANO_CLUSTER_REPAIRER_PLUS);
    }

    @Test
    void aDisabledAmbulanceDoesNothing() {
        behaviour.onTickBehavior();

        verify(bot, never()).setModule(any(Module.class));
    }

    @Test
    void aMemberWithoutHealthAbilityDoesNotSwitchModule() {
        config.enable = true;
        config.timeToCheck = 0;
        heroMap(5);
        when(group.hasGroup()).thenReturn(true);
        doReturn(Collections.singletonList(member(9, 5, true, 10, 0.1, 0, 0))).when(group).getMembers();
        doReturn(Optional.empty()).when(items).getItem(any(Ability.class),
                any(ItemFlag.class), any(ItemFlag.class), any(ItemFlag.class));
        when(bot.getModule()).thenReturn(mock(Module.class));

        behaviour.onTickBehavior();

        verify(bot, never()).setModule(any(Module.class));
    }

    @Test
    void aMemberOnAnotherMapIsIgnored() {
        config.enable = true;
        config.timeToCheck = 0;
        heroMap(5);
        when(group.hasGroup()).thenReturn(true);
        doReturn(Arrays.asList(
                member(9, 6, true, 10, 0.1, 0, 0),
                member(10, 5, false, 10, 0.1, 0, 0))).when(group).getMembers();

        behaviour.onTickBehavior();

        verify(bot, never()).setModule(any(Module.class));
    }

    @Test
    void noGroupMeansNoMemberToHelp() {
        config.enable = true;
        config.timeToCheck = 0;
        when(group.hasGroup()).thenReturn(false);

        behaviour.onTickBehavior();

        verify(group, never()).getMembers();
        verify(bot, never()).setModule(any(Module.class));
    }
}
