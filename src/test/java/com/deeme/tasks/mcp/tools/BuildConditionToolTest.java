package com.deeme.tasks.mcp.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class BuildConditionToolTest {

    private static JsonObject call(Object condition) throws Exception {
        Map<String, Object> args = new HashMap<>();
        args.put("condition", condition);
        return JsonParser.parseString(new BuildConditionTool().call(args)).getAsJsonObject();
    }

    private static String dsl(Object condition) throws Exception {
        JsonObject result = call(condition);
        assertTrue(result.get("valid").getAsBoolean(), () -> "unexpected error: " + result);
        return result.get("condition").getAsString();
    }

    private static String error(Object condition) throws Exception {
        JsonObject result = call(condition);
        assertFalse(result.get("valid").getAsBoolean());
        return result.get("error").getAsString();
    }

    private static Map<String, Object> node(String type) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", type);
        return map;
    }

    private static Map<String, Object> with(String type, String key, Object value) {
        Map<String, Object> map = node(type);
        map.put(key, value);
        return map;
    }

    @Test
    void rejectsAMissingCondition() throws Exception {
        assertEquals("Missing required parameter 'condition'", error(null));
    }

    @Test
    void rejectsAConditionThatIsNotAnObject() throws Exception {
        assertEquals("'condition' must be a JSON object with at least a 'type' field", error("hero()"));
    }

    @Test
    void rejectsANodeWithoutType() throws Exception {
        assertEquals("Every node must have a 'type' field", error(new HashMap<String, Object>()));
    }

    @Test
    void rejectsAnUnknownType() throws Exception {
        assertEquals("Unknown type: 'wat'. See conditions://schema for available types.",
                error(node("wat")));
    }

    @Test
    void rejectsChildrenOfAnUnsupportedJavaType() throws Exception {
        Map<String, Object> all = with("all", "children", List.of(new ArrayList<>()));
        assertEquals("Invalid node type: java.util.ArrayList", error(all));
    }

    @Test
    void requiresAnObjectAtTheRoot() throws Exception {
        assertEquals("'condition' must be a JSON object with at least a 'type' field", error("hero()"));
        assertEquals("'condition' must be a JSON object with at least a 'type' field", error(7));
    }

    @Test
    void wrapsBareNumbersAndBooleansUsedAsChildren() throws Exception {
        assertEquals("all(number(7), number(2.5), boolean(true))",
                dsl(with("all", "children", Arrays.asList(7, 2.5, Boolean.TRUE))));
    }

    @Test
    void buildsCombinatorsJoiningEveryChild() throws Exception {
        Map<String, Object> all = node("all");
        all.put("children", Arrays.asList("hero()", 5));
        assertEquals("all(hero(), number(5))", dsl(all));

        assertEquals("any(hero())", dsl(with("any", "children", List.of("hero()"))));
        assertEquals("one(hero())", dsl(with("one", "children", List.of("hero()"))));
        assertEquals("none(hero())", dsl(with("none", "children", List.of("hero()"))));
    }

    @Test
    void rejectsACombinatorWithoutChildren() throws Exception {
        assertEquals("Combinator conditions need at least one child",
                error(with("all", "children", new ArrayList<>())));
        assertEquals("Missing required field 'children'", error(node("any")));
    }

    @Test
    void rejectsChildrenThatAreNotAList() throws Exception {
        assertEquals("Field 'children' must be an array", error(with("all", "children", "hero()")));
    }

    @Test
    void buildsComparisons() throws Exception {
        Map<String, Object> compare = node("if");
        compare.put("a", "hero-map()");
        compare.put("operation", ">");
        compare.put("b", 3);
        assertEquals("if(hero-map() > number(3))", dsl(compare));

        Map<String, Object> equal = node("equal");
        equal.put("a", "target()");
        equal.put("b", "hero()");
        assertEquals("equal(target(), hero())", dsl(equal));
    }

    @Test
    void buildsEffectFormationAndQuestChecks() throws Exception {
        Map<String, Object> effect = with("has-effect", "effect", "singularity");
        effect.put("ship", "target()");
        assertEquals("has-effect(singularity, target())", dsl(effect));

        Map<String, Object> formation = with("has-formation", "formation", "chevron");
        formation.put("ship", "hero()");
        assertEquals("has-formation(chevron, hero())", dsl(formation));

        assertEquals("has-quest()", dsl(node("has-quest")));
    }

    @Test
    void buildsTimeWrappers() throws Exception {
        Map<String, Object> after = with("after", "seconds", 7);
        after.put("condition", "has-quest()");
        assertEquals("after(7, has-quest())", dsl(after));

        Map<String, Object> until = node("until");
        until.put("from", "has-quest()");
        until.put("until", "equal(target(), hero())");
        assertEquals("until(has-quest(), equal(target(), hero()))", dsl(until));
    }

    @Test
    void formatsWholeNumbersWithoutDecimals() throws Exception {
        Map<String, Object> after = with("after", "seconds", 7.5);
        after.put("condition", "has-quest()");
        assertEquals("after(7.5, has-quest())", dsl(after));

        Map<String, Object> whole = with("after", "seconds", 7.0);
        whole.put("condition", "has-quest()");
        assertEquals("after(7, has-quest())", dsl(whole));
    }

    @Test
    void buildsNumberPercentAndBooleanValues() throws Exception {
        assertEquals("number(5000)", dsl(with("number", "value", 5000)));
        assertEquals("percent(0.25)", dsl(with("percent", "value", 0.25)));
        assertEquals("boolean(false)", dsl(with("boolean", "value", false)));
        assertEquals("boolean(null)", dsl(node("boolean")));
    }

    @Test
    void escapesClosingParenthesesInStringValues() throws Exception {
        assertEquals("string(a\\)b)", dsl(with("string", "value", "a)b")));
        assertEquals("string()", dsl(node("string")));
    }

    @Test
    void buildsLocationMapHealthAndDistanceNodes() throws Exception {
        Map<String, Object> location = node("location");
        location.put("x", 100);
        location.put("y", 200.5);
        assertEquals("location(100, 200.5)", dsl(location));

        assertEquals("map(1-1)", dsl(with("map", "value", "1-1")));
        assertEquals("health(hero())", dsl(with("health", "ship", "hero()")));

        Map<String, Object> distance = node("distance");
        distance.put("a", "ship-loc(target())");
        distance.put("b", "ship-loc(hero())");
        assertEquals("distance(ship-loc(target()), ship-loc(hero()))", dsl(distance));

        assertEquals("ship-loc(target())", dsl(with("ship-loc", "ship", "target()")));
        assertEquals("name(target())", dsl(with("name", "ship", "target()")));
    }

    @Test
    void buildsHeroTargetAndMapShorthands() throws Exception {
        assertEquals("hero()", dsl(node("hero")));
        assertEquals("target()", dsl(node("target")));
        assertEquals("hero-map()", dsl(node("hero-map")));
    }

    @Test
    void buildsStatTypeWithoutSpaces() throws Exception {
        Map<String, Object> stat = node("stat-type");
        stat.put("key", "kills");
        stat.put("dataType", "int");
        assertEquals("stat-type(kills,int)", dsl(stat));
    }

    @Test
    void reportsMissingRequiredFields() throws Exception {
        assertEquals("Missing required field 'a'", error(with("if", "operation", ">")));
        assertEquals("Missing required field 'seconds'", error(with("after", "condition", "has-quest()")));
    }
}
