package com.deeme.tasks.mcp.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

class JsonTest {

    @Test
    void putsPrimitivesWithTheirType() {
        JsonObject object = new JsonObject();

        Json.put(object, "text", "value");
        Json.put(object, "flag", true);
        Json.put(object, "number", 42);

        assertEquals("value", object.get("text").getAsString());
        assertTrue(object.get("flag").getAsBoolean());
        assertEquals(42, object.get("number").getAsInt());
    }

    @Test
    void nullStringsBecomeJsonNull() {
        JsonObject object = new JsonObject();

        Json.put(object, "missing", (String) null);

        assertTrue(object.get("missing").isJsonNull());
    }

    @Test
    void putsRawJsonElements() {
        JsonObject object = new JsonObject();
        JsonArray array = new JsonArray();

        Json.put(object, "element", new JsonPrimitive("x"));
        Json.put(object, "array", array);

        assertEquals("x", object.get("element").getAsString());
        assertEquals(array, object.get("array"));
    }

    @Test
    void countsArrayElements() {
        JsonArray array = new JsonArray();
        assertEquals(0, Json.size(array));

        array.add("first");
        array.add(2);

        assertEquals(2, Json.size(array));
    }
}
