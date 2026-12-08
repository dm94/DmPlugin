package com.deeme.behaviours.defense;

import static com.deeme.behaviours.defense.DefenseTestSupport.callBoolean;
import static com.deeme.behaviours.defense.DefenseTestSupport.set;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.EnumSet;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.deeme.modules.pvp.AntiPush;
import com.deeme.modules.pvp.AntiPushLogic;

import eu.darkbot.api.game.entities.Entity;
import eu.darkbot.api.game.entities.Pet;
import eu.darkbot.api.game.entities.Player;
import eu.darkbot.api.game.entities.Ship;
import eu.darkbot.api.game.group.GroupMember;
import eu.darkbot.api.game.other.EntityInfo;
import eu.darkbot.api.game.other.EntityInfo.Diplomacy;
import eu.darkbot.api.game.other.Locatable;
import eu.darkbot.api.game.other.LocationInfo;
import eu.darkbot.api.managers.GroupAPI;
import eu.darkbot.api.managers.HeroAPI;
import eu.darkbot.api.managers.StatsAPI;

class DefenseModeTest {

    private static final Class<?>[] NO_ARGS = new Class<?>[0];
    private static final Class<?>[] ENTITY_ARG = new Class<?>[] { Entity.class };
    private static final Class<?>[] PLAYER_ARG = new Class<?>[] { Player.class };
    private static final Class<?>[] INT_ARG = new Class<?>[] { int.class };

    private static DefenseMode mode(DefenseConfig config, HeroAPI hero, GroupAPI group) {
        DefenseMode mode = DefenseTestSupport.newInstance(DefenseMode.class);
        set(mode, "defenseConfig", config);
        set(mode, "heroapi", hero);
        set(mode, "group", group);
        return mode;
    }

    private static DefenseMode mode(DefenseConfig config) {
        return mode(config, hero(0), mock(GroupAPI.class));
    }

    private static HeroAPI hero(int clanId) {
        HeroAPI hero = mock(HeroAPI.class);
        EntityInfo info = mock(EntityInfo.class);
        when(info.getClanId()).thenReturn(clanId);
        when(hero.getEntityInfo()).thenReturn(info);
        when(hero.getId()).thenReturn(1);
        return hero;
    }

    private static Player player(int id, boolean valid, boolean enemy, int clanId, Diplomacy diplomacy) {
        Player player = mock(Player.class);
        when(player.getId()).thenReturn(id);
        when(player.isValid()).thenReturn(valid);
        EntityInfo info = mock(EntityInfo.class);
        when(info.isEnemy()).thenReturn(enemy);
        when(info.getClanId()).thenReturn(clanId);
        when(info.getClanDiplomacy()).thenReturn(diplomacy);
        when(player.getEntityInfo()).thenReturn(info);
        return player;
    }

    private static Ship ship(int id, boolean valid, double distance) {
        Ship ship = mock(Ship.class);
        when(ship.getId()).thenReturn(id);
        when(ship.isValid()).thenReturn(valid);
        LocationInfo location = mock(LocationInfo.class);
        when(location.distanceTo(any(Locatable.class))).thenReturn(distance);
        when(ship.getLocationInfo()).thenReturn(location);
        return ship;
    }

    private static boolean call(DefenseMode mode, String method, Class<?>[] types, Object... args) {
        return callBoolean(mode, method, types, args);
    }

    @Test
    void enemyOnlyModeNeedsBothFlags() {
        DefenseConfig config = new DefenseConfig();

        config.onlyAttackEnemies = true;
        config.defendEvenAreNotEnemies = false;
        assertTrue(call(mode(config), "isEnemyOnlyMode", NO_ARGS));

        config.defendEvenAreNotEnemies = true;
        assertFalse(call(mode(config), "isEnemyOnlyMode", NO_ARGS));

        config.onlyAttackEnemies = false;
        config.defendEvenAreNotEnemies = false;
        assertFalse(call(mode(config), "isEnemyOnlyMode", NO_ARGS));
    }

    @Test
    void rejectsNullInvalidAndPetTargets() {
        DefenseConfig config = new DefenseConfig();
        DefenseMode mode = mode(config);

        assertFalse(call(mode, "isAllowedTarget", ENTITY_ARG, new Object[] { null }));

        Entity invalid = mock(Entity.class);
        when(invalid.isValid()).thenReturn(false);
        assertFalse(call(mode, "isAllowedTarget", ENTITY_ARG, invalid));

        Pet pet = mock(Pet.class);
        when(pet.isValid()).thenReturn(true);
        assertFalse(call(mode, "isAllowedTarget", ENTITY_ARG, pet));
    }

    @Test
    void inEnemyOnlyModeOnlyEnemyPlayersAreAllowed() {
        DefenseConfig config = new DefenseConfig();
        config.onlyAttackEnemies = true;
        config.defendEvenAreNotEnemies = false;
        DefenseMode mode = mode(config);

        assertFalse(call(mode, "isAllowedTarget", ENTITY_ARG,
                player(2, true, false, 0, Diplomacy.NONE)));
        assertTrue(call(mode, "isAllowedTarget", ENTITY_ARG,
                player(3, true, true, 0, Diplomacy.NONE)));

        Ship npcLike = ship(4, true, 10);
        assertTrue(call(mode, "isAllowedTarget", ENTITY_ARG, npcLike));
    }

    @Test
    void withoutEnemyOnlyModeAnyValidTargetIsAllowed() {
        DefenseConfig config = new DefenseConfig();
        config.onlyAttackEnemies = false;
        DefenseMode mode = mode(config);

        assertTrue(call(mode, "isAllowedTarget", ENTITY_ARG,
                player(2, true, false, 0, Diplomacy.NONE)));
        assertTrue(call(mode, "isAllowedTarget", ENTITY_ARG, ship(3, true, 10)));
    }

    @Test
    void doesNotHelpInvalidPlayersOrPets() {
        DefenseConfig config = new DefenseConfig();
        DefenseMode mode = mode(config);

        assertFalse(call(mode, "shouldHelpPlayer", PLAYER_ARG,
                player(2, false, false, 0, Diplomacy.NONE)));

        Player pet = mock(Player.class, Mockito.withSettings().extraInterfaces(Pet.class));
        when(pet.isValid()).thenReturn(true);
        assertFalse(call(mode, "shouldHelpPlayer", PLAYER_ARG, pet));
    }

    @Test
    void helpsClanmatesWhenClanHelpIsEnabled() {
        DefenseConfig config = new DefenseConfig();
        config.helpList = EnumSet.of(HelpList.CLAN);
        DefenseMode mode = mode(config, hero(100), mock(GroupAPI.class));

        assertTrue(call(mode, "shouldHelpPlayer", PLAYER_ARG,
                player(2, true, false, 100, Diplomacy.NONE)));
        assertFalse(call(mode, "shouldHelpPlayer", PLAYER_ARG,
                player(3, true, false, 200, Diplomacy.NONE)));
    }

    @Test
    void helpsAlliesWhenAllyHelpIsEnabled() {
        DefenseConfig config = new DefenseConfig();
        config.helpList = EnumSet.of(HelpList.ALLY);
        DefenseMode mode = mode(config);

        assertTrue(call(mode, "shouldHelpPlayer", PLAYER_ARG,
                player(2, true, false, 0, Diplomacy.ALLIED)));
        assertFalse(call(mode, "shouldHelpPlayer", PLAYER_ARG,
                player(3, true, false, 0, Diplomacy.NONE)));
    }

    @Test
    void helpsAttackedGroupMembersWhenGroupHelpIsEnabled() {
        DefenseConfig config = new DefenseConfig();
        config.helpList = EnumSet.of(HelpList.GROUP);

        GroupAPI group = mock(GroupAPI.class);
        when(group.hasGroup()).thenReturn(true);
        GroupMember member = mock(GroupMember.class);
        when(member.getId()).thenReturn(7);
        when(member.isDead()).thenReturn(false);
        when(member.isAttacked()).thenReturn(true);
        doReturn(Collections.singletonList(member)).when(group).getMembers();

        DefenseMode mode = mode(config, hero(0), group);

        assertTrue(call(mode, "shouldHelpPlayer", PLAYER_ARG,
                player(7, true, false, 0, Diplomacy.NONE)));
        assertFalse(call(mode, "shouldHelpPlayer", PLAYER_ARG,
                player(8, true, false, 0, Diplomacy.NONE)));
    }

    @Test
    void doesNotHelpDeadAttackedGroupMembers() {
        DefenseConfig config = new DefenseConfig();
        config.helpList = EnumSet.of(HelpList.GROUP);

        GroupAPI group = mock(GroupAPI.class);
        when(group.hasGroup()).thenReturn(true);
        GroupMember member = mock(GroupMember.class);
        when(member.getId()).thenReturn(7);
        when(member.isDead()).thenReturn(true);
        when(member.isAttacked()).thenReturn(true);
        doReturn(Collections.singletonList(member)).when(group).getMembers();

        assertFalse(call(mode(config, hero(0), group), "shouldHelpPlayer", PLAYER_ARG,
                player(7, true, false, 0, Diplomacy.NONE)));
    }

    @Test
    void helpsEveryoneWhoIsNotAnEnemyWhenThatHelpIsEnabled() {
        DefenseConfig config = new DefenseConfig();
        config.helpList = EnumSet.of(HelpList.EVERYONE);
        DefenseMode mode = mode(config);

        assertTrue(call(mode, "shouldHelpPlayer", PLAYER_ARG,
                player(2, true, false, 0, Diplomacy.NONE)));
        assertFalse(call(mode, "shouldHelpPlayer", PLAYER_ARG,
                player(3, true, true, 0, Diplomacy.NONE)));
    }

    @Test
    void doesNotHelpAnyoneWhenTheHelpListIsEmpty() {
        DefenseConfig config = new DefenseConfig();
        config.helpList = EnumSet.noneOf(HelpList.class);

        assertFalse(call(mode(config), "shouldHelpPlayer", PLAYER_ARG,
                player(2, true, false, 0, Diplomacy.NONE)));
    }

    @Test
    void keepsAValidPreviousTargetInRange() {
        DefenseConfig config = new DefenseConfig();
        config.rangeForAttackedEnemy = 1500;
        DefenseMode mode = mode(config);
        set(mode, "target", ship(2, true, 10));

        assertTrue(call(mode, "hasPreviousTarget", NO_ARGS));
    }

    @Test
    void dropsThePreviousTargetWhenItIsOutOfRange() {
        DefenseConfig config = new DefenseConfig();
        config.rangeForAttackedEnemy = 1500;
        DefenseMode mode = mode(config);
        set(mode, "target", ship(2, true, 2000));

        assertFalse(call(mode, "hasPreviousTarget", NO_ARGS));
    }

    @Test
    void dropsMissingInvalidOrSelfTargets() {
        DefenseConfig config = new DefenseConfig();
        DefenseMode mode = mode(config);

        set(mode, "target", null);
        assertFalse(call(mode, "hasPreviousTarget", NO_ARGS));

        set(mode, "target", ship(2, false, 10));
        assertFalse(call(mode, "hasPreviousTarget", NO_ARGS));

        set(mode, "target", ship(1, true, 10));
        assertFalse(call(mode, "hasPreviousTarget", NO_ARGS));
    }

    @Test
    void dropsPetPreviousTargets() {
        DefenseConfig config = new DefenseConfig();
        DefenseMode mode = mode(config);
        Pet pet = mock(Pet.class);
        when(pet.isValid()).thenReturn(true);
        when(pet.getId()).thenReturn(2);
        LocationInfo location = mock(LocationInfo.class);
        when(location.distanceTo(any(Locatable.class))).thenReturn(10.0);
        when(pet.getLocationInfo()).thenReturn(location);
        set(mode, "target", pet);

        assertFalse(call(mode, "hasPreviousTarget", NO_ARGS));
    }

    @Test
    void dropsPreviousTargetsThatAreNotAllowedInEnemyOnlyMode() {
        DefenseConfig config = new DefenseConfig();
        config.onlyAttackEnemies = true;
        config.defendEvenAreNotEnemies = false;
        DefenseMode mode = mode(config);
        Player friendly = player(2, true, false, 0, Diplomacy.NONE);
        LocationInfo location = mock(LocationInfo.class);
        when(location.distanceTo(any(Locatable.class))).thenReturn(10.0);
        when(friendly.getLocationInfo()).thenReturn(location);
        set(mode, "target", friendly);

        assertFalse(call(mode, "hasPreviousTarget", NO_ARGS));
    }

    @Test
    void ignoresPlayersTrackedByAntiPush() {
        AntiPush antiPush = new AntiPush();
        antiPush.enable = true;
        antiPush.maxKills = 1;
        antiPush.playersKilled.add(5);
        AntiPushLogic logic = new AntiPushLogic(mock(HeroAPI.class), mock(StatsAPI.class), antiPush);

        DefenseMode mode = mode(new DefenseConfig());
        set(mode, "antiPushLogic", logic);

        assertTrue(call(mode, "isIgnoredPlayer", INT_ARG, 5));
        assertFalse(call(mode, "isIgnoredPlayer", INT_ARG, 6));
    }

    @Test
    void doesNotIgnoreAnyoneWithoutAntiPush() {
        DefenseMode mode = mode(new DefenseConfig());
        set(mode, "antiPushLogic", null);

        assertFalse(call(mode, "isIgnoredPlayer", INT_ARG, 5));
    }
}
