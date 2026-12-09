package com.deeme.tasks.mcp.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class ValidateConditionToolTest {

    private final ValidateConditionTool tool = new ValidateConditionTool();

    private static JsonObject parse(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    @Test
    void describesItself() {
        assertEquals("validate_condition", tool.getName());
        assertTrue(tool.getDescription().contains("DSL"));
    }

    @Test
    void theSchemaRequiresAConditionString() {
        JsonObject schema = tool.getInputSchema();

        assertEquals("object", schema.get("type").getAsString());
        assertEquals("string", schema.getAsJsonObject("properties")
                .getAsJsonObject("condition").get("type").getAsString());
        JsonArray required = schema.getAsJsonArray("required");
        assertEquals("condition", required.get(0).getAsString());
        assertTrue(schema.getAsJsonArray("_examples").size() >= 3);
    }

    @Test
    void reportsAMissingCondition() throws Exception {
        JsonObject result = parse(tool.call(Collections.emptyMap()));

        assertFalse(result.get("valid").getAsBoolean());
        assertTrue(result.get("error").getAsString().contains("condition"));
    }

    @Test
    void reportsABlankCondition() throws Exception {
        Map<String, Object> args = new HashMap<>();
        args.put("condition", "   ");

        JsonObject result = parse(tool.call(args));

        assertFalse(result.get("valid").getAsBoolean());
        assertTrue(result.get("error").getAsString().contains("condition"));
    }

    @Test
    void returnsADecisionForAValidCondition() throws Exception {
        Map<String, Object> args = new HashMap<>();
        args.put("condition", "boolean(true)");

        JsonObject result = parse(tool.call(args));

        assertNotNull(result.get("valid"));
        assertTrue(result.get("valid").isJsonPrimitive());
        assertEquals("boolean(true)", result.get("condition").getAsString());
    }

    @Test
    void returnsADecisionForAnInvalidCondition() throws Exception {
        Map<String, Object> args = new HashMap<>();
        args.put("condition", "all(");

        JsonObject result = parse(tool.call(args));

        assertNotNull(result.get("valid"));
        assertEquals("all(", result.get("condition").getAsString());
    }
}
