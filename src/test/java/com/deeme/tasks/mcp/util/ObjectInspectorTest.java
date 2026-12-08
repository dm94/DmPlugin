package com.deeme.tasks.mcp.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

class ObjectInspectorTest {

    private static Map<String, Object> nested() {
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("inner", "value");

        Map<String, Object> outer = new LinkedHashMap<>();
        outer.put("outer", inner);
        return outer;
    }

    @Test
    void describesTheRootObject() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("answer", 42);

        JsonObject snapshot = new ObjectInspector(2, 10).inspect("sample", root, "");

        assertEquals("sample", snapshot.get("root").getAsString());
        assertEquals("", snapshot.get("path").getAsString());
        assertEquals("java.util.LinkedHashMap", snapshot.get("type").getAsString());
        assertEquals(42, snapshot.getAsJsonObject("value").get("answer").getAsInt());
    }

    @Test
    void reportsNullRoots() {
        JsonObject snapshot = new ObjectInspector(2, 10).inspect("nothing", null, "");

        assertEquals("null", snapshot.get("type").getAsString());
        assertTrue(snapshot.get("value").isJsonNull());
    }

    @Test
    void navigatesNestedPaths() {
        JsonObject snapshot = new ObjectInspector(2, 10).inspect("sample", nested(), "  outer.inner  ");

        assertEquals("outer.inner", snapshot.get("path").getAsString());
        assertEquals("value", snapshot.get("value").getAsString());
    }

    @Test
    void navigatesArrayIndexes() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("values", Arrays.asList(10, 20, 30));

        JsonObject snapshot = new ObjectInspector(2, 10).inspect("sample", root, "values.1");

        assertEquals(20, snapshot.get("value").getAsInt());
    }

    @Test
    void reportsMissingPaths() {
        JsonObject snapshot = new ObjectInspector(2, 10).inspect("sample", nested(), "outer.missing");

        JsonObject value = snapshot.getAsJsonObject("value");
        assertEquals("error", value.get("kind").getAsString());
        assertTrue(value.get("message").getAsString().contains("Path segment not found"));
    }

    @Test
    void reportsNonNumericArrayIndexes() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("values", Arrays.asList(1, 2));

        JsonObject snapshot = new ObjectInspector(2, 10).inspect("sample", root, "values.first");

        JsonObject value = snapshot.getAsJsonObject("value");
        assertEquals("error", value.get("kind").getAsString());
        assertTrue(value.get("message").getAsString().contains("Expected numeric index"));
    }

    @Test
    void cutsObjectsAtTheMaximumDepth() {
        Map<String, Object> child = new LinkedHashMap<>();
        child.put("grand", 1);
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("child", child);

        JsonObject snapshot = new ObjectInspector(1, 10).inspect("sample", root, "");

        JsonObject childValue = snapshot.getAsJsonObject("value").getAsJsonObject("child");
        assertTrue(childValue.get("truncated").getAsBoolean());
        assertEquals("max_depth", childValue.get("reason").getAsString());
    }

    @Test
    void cutsArraysAtTheMaximumDepth() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("values", Arrays.asList(1, 2));

        JsonObject snapshot = new ObjectInspector(0, 10).inspect("sample", root, "");

        JsonObject value = snapshot.getAsJsonObject("value");
        assertTrue(value.get("truncated").getAsBoolean());
        assertEquals("max_depth", value.get("reason").getAsString());
    }

    @Test
    void truncatesLongArraysAndSaysHowManyWereLeft() {
        JsonObject snapshot = new ObjectInspector(2, 2)
                .inspect("sample", Arrays.asList("a", "b", "c"), "");

        JsonArray values = snapshot.getAsJsonArray("value");
        assertEquals(3, values.size());
        assertEquals("a", values.get(0).getAsString());
        assertEquals("b", values.get(1).getAsString());

        JsonObject marker = values.get(2).getAsJsonObject();
        assertTrue(marker.get("truncated").getAsBoolean());
        assertEquals(2, marker.get("included").getAsInt());
        assertEquals(3, marker.get("total").getAsInt());
    }

    @Test
    void truncatesWideObjectsAndSaysHowManyWereLeft() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("first", 1);
        root.put("second", 2);
        root.put("third", 3);

        JsonObject snapshot = new ObjectInspector(2, 2).inspect("sample", root, "");

        JsonObject value = snapshot.getAsJsonObject("value");
        assertEquals(1, value.get("first").getAsInt());
        assertEquals(2, value.get("second").getAsInt());

        JsonObject marker = value.getAsJsonObject("__truncated__");
        assertTrue(marker.get("truncated").getAsBoolean());
        assertEquals(2, marker.get("included").getAsInt());
        assertEquals(3, marker.get("total").getAsInt());
    }
}
