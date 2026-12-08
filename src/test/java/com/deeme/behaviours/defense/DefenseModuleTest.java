package com.deeme.behaviours.defense;

import static com.deeme.behaviours.defense.DefenseTestSupport.callBoolean;
import static com.deeme.behaviours.defense.DefenseTestSupport.set;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.deeme.types.ShipAttacker;

import eu.darkbot.api.game.entities.Entity;
import eu.darkbot.api.game.entities.Pet;
import eu.darkbot.api.game.entities.Player;
import eu.darkbot.api.game.entities.Ship;
import eu.darkbot.api.game.other.EntityInfo;
import eu.darkbot.api.game.other.Locatable;
import eu.darkbot.api.game.other.LocationInfo;
import eu.darkbot.api.managers.HeroAPI;
import eu.darkbot.api.managers.MovementAPI;

class DefenseModuleTest {

    private static final Class<?>[] NO_ARGS = new Class<?>[0];
    private static final Class<?>[] ENTITY_ARG = new Class<?>[] { Entity.class };

    private static DefenseModule module(DefenseConfig config, HeroAPI hero, MovementAPI movement,
            ShipAttacker attacker, Entity target) {
        DefenseModule module = DefenseTestSupport.newInstance(DefenseModule.class);
        set(module, "defenseConfig", config);
        set(module, "heroapi", hero);
        set(module, "movement", movement);
        set(module, "shipAttacker", attacker);
        set(module, "target", target);
        return module;
    }

    private static ShipAttacker attacker(Ship target) {
        ShipAttacker attacker = DefenseTestSupport.newInstance(ShipAttacker.class);
        set(attacker, "target", target);
        return attacker;
    }

    private static HeroAPI hero() {
        HeroAPI hero = mock(HeroAPI.class);
        when(hero.getId()).thenReturn(1);
        return hero;
    }

    private static Player player(int id, boolean valid, boolean enemy) {
        Player player = mock(Player.class);
        when(player.getId()).thenReturn(id);
        when(player.isValid()).thenReturn(valid);
        EntityInfo info = mock(EntityInfo.class);
        when(info.isEnemy()).thenReturn(enemy);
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

    @Test
    void enemyOnlyModeNeedsBothFlags() {
        DefenseConfig config = new DefenseConfig();

        config.onlyAttackEnemies = true;
        config.defendEvenAreNotEnemies = false;
        assertTrue(callBoolean(module(config, hero(), mock(MovementAPI.class), attacker(null), null),
                "isEnemyOnlyMode", NO_ARGS));

        config.defendEvenAreNotEnemies = true;
        assertFalse(callBoolean(module(config, hero(), mock(MovementAPI.class), attacker(null), null),
                "isEnemyOnlyMode", NO_ARGS));

        config.onlyAttackEnemies = false;
        config.defendEvenAreNotEnemies = false;
        assertFalse(callBoolean(module(config, hero(), mock(MovementAPI.class), attacker(null), null),
                "isEnemyOnlyMode", NO_ARGS));
    }

    @Test
    void anyEntityIsANonEnemyTargetWhenEnemyOnlyModeIsOff() {
        DefenseConfig config = new DefenseConfig();
        config.onlyAttackEnemies = false;
        DefenseModule module = module(config, hero(), mock(MovementAPI.class), attacker(null), null);

        assertFalse(callBoolean(module, "isNonEnemyTarget", ENTITY_ARG, new Object[] { null }));
        assertFalse(callBoolean(module, "isNonEnemyTarget", ENTITY_ARG, player(2, true, false)));
    }

    @Test
    void detectsPetsAndFriendlyPlayersAsNonEnemyTargets() {
        DefenseConfig config = new DefenseConfig();
        config.onlyAttackEnemies = true;
        config.defendEvenAreNotEnemies = false;
        DefenseModule module = module(config, hero(), mock(MovementAPI.class), attacker(null), null);

        assertFalse(callBoolean(module, "isNonEnemyTarget", ENTITY_ARG, new Object[] { null }));

        Entity invalid = mock(Entity.class);
        when(invalid.isValid()).thenReturn(false);
        assertFalse(callBoolean(module, "isNonEnemyTarget", ENTITY_ARG, invalid));

        Pet pet = mock(Pet.class);
        when(pet.isValid()).thenReturn(true);
        assertTrue(callBoolean(module, "isNonEnemyTarget", ENTITY_ARG, pet));

        assertTrue(callBoolean(module, "isNonEnemyTarget", ENTITY_ARG, player(2, true, false)));
        assertFalse(callBoolean(module, "isNonEnemyTarget", ENTITY_ARG, player(3, true, true)));
        assertFalse(callBoolean(module, "isNonEnemyTarget", ENTITY_ARG, ship(4, true, 10)));
    }

    @Test
    void isNotUnderAttackWithoutATarget() {
        DefenseConfig config = new DefenseConfig();
        config.onlyAttackEnemies = false;
        DefenseModule module = module(config, hero(), mock(MovementAPI.class), attacker(null), null);

        assertFalse(callBoolean(module, "isUnderAttack", NO_ARGS));
    }

    @Test
    void ignoresSelfMissingAndPetTargets() {
        DefenseConfig config = new DefenseConfig();
        config.onlyAttackEnemies = false;
        HeroAPI hero = hero();

        assertFalse(callBoolean(module(config, hero, mock(MovementAPI.class), attacker(null), ship(1, true, 10)),
                "isUnderAttack", NO_ARGS));
        assertFalse(callBoolean(module(config, hero, mock(MovementAPI.class), attacker(null), ship(2, false, 10)),
                "isUnderAttack", NO_ARGS));

        Pet pet = mock(Pet.class);
        when(pet.getId()).thenReturn(2);
        when(pet.isValid()).thenReturn(true);
        assertFalse(callBoolean(module(config, hero, mock(MovementAPI.class), attacker(null), pet),
                "isUnderAttack", NO_ARGS));
    }

    @Test
    void attacksAReachableTargetInRange() {
        DefenseConfig config = new DefenseConfig();
        config.onlyAttackEnemies = false;
        Ship target = ship(10, true, 10);
        MovementAPI movement = mock(MovementAPI.class);
        when(movement.canMove(target)).thenReturn(true);
        ShipAttacker attacker = attacker(null);

        DefenseModule module = module(config, hero(), movement, attacker, target);

        assertTrue(callBoolean(module, "isUnderAttack", NO_ARGS));
        assertSame(target, attacker.getTarget());
    }

    @Test
    void dropsATargetThatIsOutOfRange() {
        DefenseConfig config = new DefenseConfig();
        config.onlyAttackEnemies = false;
        Ship target = ship(10, true, 2000);
        ShipAttacker attacker = attacker(null);

        DefenseModule module = module(config, hero(), mock(MovementAPI.class), attacker, target);

        assertFalse(callBoolean(module, "isUnderAttack", NO_ARGS));
        assertNull(attacker.getTarget());
    }

    @Test
    void dropsATargetTheShipCannotReach() {
        DefenseConfig config = new DefenseConfig();
        config.onlyAttackEnemies = false;
        Ship target = ship(10, true, 10);
        MovementAPI movement = mock(MovementAPI.class);
        when(movement.canMove(target)).thenReturn(false);
        ShipAttacker attacker = attacker(null);

        DefenseModule module = module(config, hero(), movement, attacker, target);

        assertFalse(callBoolean(module, "isUnderAttack", NO_ARGS));
        assertNull(attacker.getTarget());
    }

    @Test
    void keepsAttackingAnEnemyTheHeroAlreadyTargets() {
        DefenseConfig config = new DefenseConfig();
        config.onlyAttackEnemies = false;
        config.ignoreEnemies = false;
        Ship alreadyTargeted = ship(20, true, 10);
        Ship target = ship(10, true, 2000);

        DefenseModule module = module(config, hero(), mock(MovementAPI.class), attacker(alreadyTargeted), target);

        assertTrue(callBoolean(module, "isUnderAttack", NO_ARGS));
    }

    @Test
    void stopsDefendingAFriendlyTargetInEnemyOnlyMode() {
        DefenseConfig config = new DefenseConfig();
        config.onlyAttackEnemies = true;
        config.defendEvenAreNotEnemies = false;
        Player friendly = player(10, true, false);
        HeroAPI hero = hero();
        when(hero.getLocalTarget()).thenReturn(friendly);
        ShipAttacker attacker = attacker(null);

        DefenseModule module = module(config, hero, mock(MovementAPI.class), attacker, friendly);

        assertFalse(callBoolean(module, "isUnderAttack", NO_ARGS));
        assertNull(DefenseTestSupport.get(module, "target"));
        verify(hero).setLocalTarget(null);
    }

    @Test
    void canSendAttackUnlessANonEnemyIsTargeted() {
        DefenseConfig config = new DefenseConfig();
        config.onlyAttackEnemies = true;
        config.defendEvenAreNotEnemies = false;
        HeroAPI hero = hero();
        DefenseModule module = module(config, hero, mock(MovementAPI.class), attacker(null), null);

        assertTrue(callBoolean(module, "canSendAttack", NO_ARGS));

        Player friendly = player(2, true, false);
        when(hero.getTarget()).thenReturn(friendly);
        assertFalse(callBoolean(module, "canSendAttack", NO_ARGS));
    }

    @Test
    void cannotSendAttackWhenTheAttackerTargetsANonEnemy() {
        DefenseConfig config = new DefenseConfig();
        config.onlyAttackEnemies = true;
        config.defendEvenAreNotEnemies = false;
        Player friendly = player(2, true, false);
        DefenseModule module = module(config, hero(), mock(MovementAPI.class), attacker(friendly), null);

        assertFalse(callBoolean(module, "canSendAttack", NO_ARGS));
    }

    @Test
    void statusIncludesTheTimeoutCounter() {
        DefenseConfig config = new DefenseConfig();
        config.maxSecondsTimeOut = 15;
        ShipAttacker attacker = attacker(null);
        HeroAPI hero = hero();
        DefenseModule module = module(config, hero, mock(MovementAPI.class), attacker, null);
        set(module, "engagementTracker", new com.deeme.shared.TargetEngagementTracker(hero));

        String status = module.getStatus();

        assertTrue(status.startsWith("Defense Mode | "));
        assertTrue(status.contains("/15"));
    }
}
