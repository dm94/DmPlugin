package com.deeme.tasks.mcp.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.game.other.Location;
import eu.darkbot.api.managers.MovementAPI;

class MoveToToolTest {

    private MovementAPI movement;
    private MoveToTool tool;

    @BeforeEach
    void setUp() {
        movement = mock(MovementAPI.class);
        Location here = mock(Location.class);
        when(here.getX()).thenReturn(100.0);
        when(here.getY()).thenReturn(200.0);
        when(movement.getCurrentLocation()).thenReturn(here);
        tool = new MoveToTool(movement);
    }

    private static JsonObject parse(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    @Test
    void describesItself() {
        assertEquals("move", tool.getName());
        assertTrue(tool.getDescription().contains("goto"));
        assertEquals("object", tool.getInputSchema().get("type").getAsString());
    }

    @Test
    void gotoMovesWhenThePositionIsReachable() {
        when(movement.canMove(10.0, 20.0)).thenReturn(true);
        when(movement.isMoving()).thenReturn(true);

        Map<String, Object> args = new HashMap<>();
        args.put("action", "goto");
        args.put("x", 10);
        args.put("y", 20);

        JsonObject result = parse(tool.call(args));

        assertEquals("goto", result.get("action").getAsString());
        assertEquals(10.0, result.get("x").getAsDouble());
        assertEquals(20.0, result.get("y").getAsDouble());
        assertEquals(100.0, result.getAsJsonObject("current_location").get("x").getAsDouble());
        assertTrue(result.get("moving").getAsBoolean());
        verify(movement).moveTo(10.0, 20.0);
    }

    @Test
    void gotoRejectsAnUnreachablePosition() {
        when(movement.canMove(anyDouble(), anyDouble())).thenReturn(false);

        Map<String, Object> args = new HashMap<>();
        args.put("action", "goto");
        args.put("x", "5.5");
        args.put("y", "6.5");

        JsonObject result = parse(tool.call(args));

        assertTrue(result.get("error").getAsString().contains("Cannot move"));
        verify(movement, never()).moveTo(anyDouble(), anyDouble());
    }

    @Test
    void gotoWithoutCoordinatesFails() {
        Map<String, Object> args = new HashMap<>();
        args.put("action", "goto");
        args.put("x", 1);

        assertTrue(parse(tool.call(args)).get("error").isJsonPrimitive());
    }

    @Test
    void gotoWithBadCoordinatesFails() {
        Map<String, Object> args = new HashMap<>();
        args.put("action", "goto");
        args.put("x", "abc");
        args.put("y", 2);

        assertTrue(parse(tool.call(args)).get("error").getAsString().contains("Invalid coordinates"));
    }

    @Test
    void randomMovesToARandomSpot() {
        Map<String, Object> args = Collections.singletonMap("action", "random");

        JsonObject result = parse(tool.call(args));

        assertEquals("random", result.get("action").getAsString());
        verify(movement).moveRandom();
    }

    @Test
    void stopHonoursTheHardFlag() {
        Map<String, Object> args = new HashMap<>();
        args.put("action", "stop");
        args.put("stop_hard", true);

        JsonObject result = parse(tool.call(args));

        assertEquals("stop", result.get("action").getAsString());
        verify(movement).stop(true);
    }

    @Test
    void stopDefaultsToSoftStop() {
        tool.call(Collections.singletonMap("action", "stop"));

        verify(movement).stop(false);
    }

    @Test
    void unknownActionIsAnError() {
        assertTrue(parse(tool.call(Collections.singletonMap("action", "fly")))
                .get("error").getAsString().contains("Unknown"));
        assertTrue(parse(tool.call(Collections.emptyMap()))
                .get("error").getAsString().contains("Unknown"));
    }
}
