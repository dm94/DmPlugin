package com.deeme.shared.movement;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import eu.darkbot.api.PluginAPI;
import eu.darkbot.api.config.types.Condition;
import eu.darkbot.api.game.entities.Entity;
import eu.darkbot.api.game.entities.Ship;
import eu.darkbot.api.game.group.GroupMember;
import eu.darkbot.api.game.other.GameMap;
import eu.darkbot.api.game.other.Locatable;
import eu.darkbot.api.game.other.Location;
import eu.darkbot.api.game.other.LocationInfo;
import eu.darkbot.api.managers.GroupAPI;
import eu.darkbot.api.managers.HeroAPI;
import eu.darkbot.api.managers.MovementAPI;
import eu.darkbot.shared.utils.SafetyFinder;

class ExtraMovementLogicTest {

    private PluginAPI api;
    private HeroAPI hero;
    private MovementAPI movement;
    private SafetyFinder safety;
    private GroupAPI group;
    private LocationInfo heroLocation;
    private MovementConfig config;
    private ExtraMovementLogic logic;

    @BeforeEach
    void setUp() {
        api = mock(PluginAPI.class);
        hero = mock(HeroAPI.class);
        movement = mock(MovementAPI.class);
        safety = mock(SafetyFinder.class);
        group = mock(GroupAPI.class);
        heroLocation = mock(LocationInfo.class);
        config = new MovementConfig();

        GameMap map = mock(GameMap.class);
        when(map.getId()).thenReturn(1);
        when(hero.getMap()).thenReturn(map);
        when(hero.getLocationInfo()).thenReturn(heroLocation);
        when(group.hasGroup()).thenReturn(false);
        when(api.getAPI(GroupAPI.class)).thenReturn(group);
        when(api.requireInstance(SafetyFinder.class)).thenReturn(safety);

        logic = new ExtraMovementLogic(api, hero, movement, config);
    }

    private void condition(MovementWithConditions slot, Condition.Result result, MovementModeEnum mode) {
        Condition condition = mock(Condition.class);
        when(condition.get(api)).thenReturn(result);
        slot.condition = condition;
        slot.movementMode = mode;
    }

    private void targetAt(double distance) {
        Ship ship = mock(Ship.class);
        Location destination = mock(Location.class);
        when(ship.isValid()).thenReturn(true);
        when(ship.getLocationInfo()).thenReturn(mock(LocationInfo.class));
        when(ship.getDestination()).thenReturn(Optional.of(destination));
        when(hero.getTargetAs(Ship.class)).thenReturn(ship);
        when(heroLocation.distanceTo(any(Locatable.class))).thenReturn(distance);
    }

    @Test
    void movesToAFarTargetInTheDefaultVsMode() {
        targetAt(1000);
        when(movement.canMove(any(Locatable.class))).thenReturn(true);

        logic.tick();

        verify(movement).moveTo(any(Location.class));
    }

    @Test
    void doesNotMoveToABlockedTarget() {
        targetAt(1000);
        when(movement.canMove(any(Locatable.class))).thenReturn(false);

        logic.tick();

        verify(movement, never()).moveTo(any(Location.class));
    }

    @Test
    void circlesACloseTargetWhenItIsNotMoving() {
        targetAt(100);
        when(movement.isMoving()).thenReturn(false);

        logic.tick();

        verify(movement).moveTo(any(Location.class));
    }

    @Test
    void keepsItsPositionWhenTheCloseTargetIsMoving() {
        targetAt(100);
        when(movement.isMoving()).thenReturn(true);

        logic.tick();

        verify(movement, never()).moveTo(any(Location.class));
    }

    @Test
    void usesTheEntityWhenTheTargetIsNotAShip() {
        Entity entity = mock(Entity.class);
        when(entity.isValid()).thenReturn(true);
        when(entity.getLocationInfo()).thenReturn(mock(LocationInfo.class));
        when(hero.getTarget()).thenReturn(entity);
        when(heroLocation.distanceTo(any(Locatable.class))).thenReturn(1000.0);
        when(movement.canMove(any(Locatable.class))).thenReturn(true);

        logic.tick();

        verify(movement).moveTo(any(Location.class));
    }

    @Test
    void usesTheLocalTargetAsDirection() {
        eu.darkbot.api.game.other.Lockable lockable = mock(eu.darkbot.api.game.other.Lockable.class);
        when(lockable.isValid()).thenReturn(true);
        when(lockable.getLocationInfo()).thenReturn(mock(LocationInfo.class));
        when(hero.getLocalTarget()).thenReturn(lockable);
        when(heroLocation.distanceTo(any(Locatable.class))).thenReturn(1000.0);
        when(movement.canMove(any(Locatable.class))).thenReturn(true);

        logic.tick();

        verify(movement).moveTo(any(Location.class));
    }

    @Test
    void doesNothingWithoutATarget() {
        logic.tick();

        verify(movement, never()).moveTo(any(Location.class));
        verify(movement, never()).moveRandom();
    }

    @Test
    void movesRandomlyWhenItIsNotMovingInRandomMode() {
        condition(config.movementCondtion1, Condition.Result.ALLOW, MovementModeEnum.RANDOM);
        when(movement.isMoving()).thenReturn(false);

        logic.tick();

        verify(movement).moveRandom();
    }

    @Test
    void doesNotMoveRandomlyWhenItIsAlreadyMoving() {
        condition(config.movementCondtion1, Condition.Result.ALLOW, MovementModeEnum.RANDOM);
        when(movement.isMoving()).thenReturn(true);
        when(movement.isOutOfMap()).thenReturn(false);

        logic.tick();

        verify(movement, never()).moveRandom();
    }

    @Test
    void movesRandomlyWhenOutsideTheMap() {
        condition(config.movementCondtion1, Condition.Result.ALLOW, MovementModeEnum.RANDOM);
        when(movement.isMoving()).thenReturn(true);
        when(movement.isOutOfMap()).thenReturn(true);

        logic.tick();

        verify(movement).moveRandom();
    }

    @Test
    void usesTheFirstConditionThatAllows() {
        condition(config.movementCondtion1, Condition.Result.DENY, MovementModeEnum.VS);
        condition(config.movementCondtion2, Condition.Result.ALLOW, MovementModeEnum.RANDOM);
        condition(config.movementCondtion3, Condition.Result.ALLOW, MovementModeEnum.VS);
        when(movement.isMoving()).thenReturn(false);

        logic.tick();

        verify(movement).moveRandom();
    }

    @Test
    void checksEveryConditionUntilOneAllows() {
        condition(config.movementCondtion1, Condition.Result.DENY, MovementModeEnum.VS);
        condition(config.movementCondtion2, Condition.Result.DENY, MovementModeEnum.VS);
        condition(config.movementCondtion3, Condition.Result.DENY, MovementModeEnum.VS);
        condition(config.movementCondtion4, Condition.Result.DENY, MovementModeEnum.VS);
        condition(config.movementCondtion5, Condition.Result.ALLOW, MovementModeEnum.RANDOM);
        when(movement.isMoving()).thenReturn(false);

        logic.tick();

        verify(movement).moveRandom();
    }

    @Test
    void fallsBackToTheDefaultModeWhenNoConditionAllows() {
        condition(config.movementCondtion1, Condition.Result.DENY, MovementModeEnum.RANDOM);
        config.defaultMovementMode = MovementModeEnum.GROUPVS;
        targetAt(1000);
        when(movement.canMove(any(Locatable.class))).thenReturn(true);

        logic.tick();

        verify(movement).moveTo(any(Location.class));
    }

    @Test
    void vsSafetyUsesVsWhenTheSafetyFinderIsNotMoving() {
        condition(config.movementCondtion1, Condition.Result.ALLOW, MovementModeEnum.VSSAFETY);
        when(safety.tick()).thenReturn(false);
        targetAt(1000);
        when(movement.canMove(any(Locatable.class))).thenReturn(true);

        logic.tick();

        verify(movement).moveTo(any(Location.class));
    }

    @Test
    void vsSafetyDoesNotMoveWhenTheSafetyFinderMoves() {
        condition(config.movementCondtion1, Condition.Result.ALLOW, MovementModeEnum.VSSAFETY);
        when(safety.tick()).thenReturn(true);
        targetAt(1000);

        logic.tick();

        verify(movement, never()).moveTo(any(Location.class));
    }

    @Test
    void groupVsMovesToAFarMember() {
        condition(config.movementCondtion1, Condition.Result.ALLOW, MovementModeEnum.GROUPVS);
        GroupMember member = member(2000);
        doReturn(Collections.singletonList(member)).when(group).getMembers();

        logic.tick();

        verify(movement).moveTo(member.getLocation());
    }

    @Test
    void groupVsFightsACloseMember() {
        condition(config.movementCondtion1, Condition.Result.ALLOW, MovementModeEnum.GROUPVS);
        GroupMember member = member(100);
        doReturn(Collections.singletonList(member)).when(group).getMembers();
        targetAt(1000);
        when(movement.canMove(any(Locatable.class))).thenReturn(true);

        logic.tick();

        verify(movement).moveTo(any(Location.class));
        verify(movement, never()).moveTo(member.getLocation());
    }

    @Test
    void groupVsWithoutGroupFallsBackToVs() {
        condition(config.movementCondtion1, Condition.Result.ALLOW, MovementModeEnum.GROUPVS);

        logic.tick();

        verify(movement, never()).moveTo(any(Location.class));
    }

    @Test
    void groupVsIgnoresDeadMembers() {
        condition(config.movementCondtion1, Condition.Result.ALLOW, MovementModeEnum.GROUPVS);
        when(group.hasGroup()).thenReturn(true);
        GroupMember member = member(100);
        when(member.isDead()).thenReturn(true);
        doReturn(Collections.singletonList(member)).when(group).getMembers();

        logic.tick();

        verify(movement, never()).moveTo(member.getLocation());
    }

    @Test
    void groupVsSafetyMovesWithTheGroupWhenSafe() {
        condition(config.movementCondtion1, Condition.Result.ALLOW, MovementModeEnum.GROUPVSSAFETY);
        when(safety.tick()).thenReturn(true);
        GroupMember member = member(2000);
        doReturn(Collections.singletonList(member)).when(group).getMembers();

        logic.tick();

        verify(movement).moveTo(member.getLocation());
    }

    @Test
    void groupVsSafetyDoesNothingWhenUnsafe() {
        condition(config.movementCondtion1, Condition.Result.ALLOW, MovementModeEnum.GROUPVSSAFETY);
        when(safety.tick()).thenReturn(false);
        GroupMember member = member(2000);

        logic.tick();

        verify(movement, never()).moveTo(member.getLocation());
    }

    private GroupMember member(double distance) {
        GroupMember member = mock(GroupMember.class);
        Location location = mock(Location.class);
        when(location.distanceTo(any(Locatable.class))).thenReturn(distance);
        when(member.getLocation()).thenReturn(location);
        when(member.getMapId()).thenReturn(1);
        when(group.hasGroup()).thenReturn(true);
        return member;
    }
}
