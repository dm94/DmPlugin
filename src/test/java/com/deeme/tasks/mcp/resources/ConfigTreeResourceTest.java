package com.deeme.tasks.mcp.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.config.ConfigSetting;
import eu.darkbot.api.managers.ConfigAPI;

class ConfigTreeResourceTest {

    private static JsonObject parse(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    @SuppressWarnings("unchecked")
    private static ConfigSetting<Object> leaf(Class<?> type, Object value) {
        ConfigSetting<Object> setting = mock(ConfigSetting.class);
        doReturn(type).when(setting).getType();
        when(setting.getValue()).thenReturn(value);
        return setting;
    }

    @SuppressWarnings("rawtypes")
    private static ConfigSetting.Parent<?> parent(Map<String, ConfigSetting<?>> children) {
        ConfigSetting.Parent parent = mock(ConfigSetting.Parent.class);
        doReturn(children).when(parent).getChildren();
        return parent;
    }

    @Test
    void describesItself() {
        ConfigTreeResource resource = new ConfigTreeResource(mock(ConfigAPI.class));

        assertEquals("bot://config/tree", resource.getUri());
        assertEquals("Config Tree", resource.getName());
        assertTrue(resource.getDescription().contains("config"));
    }

    @Test
    void listsTheRootChildren() {
        Map<String, ConfigSetting<?>> children = new LinkedHashMap<>();
        children.put("general", parent(new LinkedHashMap<>()));
        children.put("loot", leaf(Integer.class, 5));

        ConfigAPI api = mock(ConfigAPI.class);
        ConfigSetting.Parent<?> root = parent(children);
        doReturn(root).when(api).getConfigRoot();

        JsonObject result = parse(new ConfigTreeResource(api).read("bot://config/tree"));

        assertEquals("(root)", result.get("path").getAsString());
        assertEquals("parent", result.get("type").getAsString());
        assertEquals(2, result.get("child_count").getAsInt());
        assertEquals("general", result.getAsJsonArray("children").get(0)
                .getAsJsonObject().get("name").getAsString());
    }

    @Test
    void showsAnEmptyChildList() {
        ConfigAPI api = mock(ConfigAPI.class);
        ConfigSetting.Parent<?> root = parent(null);
        doReturn(root).when(api).getConfigRoot();

        JsonObject result = parse(new ConfigTreeResource(api).read("bot://config/tree"));

        assertEquals(0, result.get("child_count").getAsInt());
        assertTrue(result.getAsJsonArray("children").isEmpty());
    }

    @Test
    void readsAPathFromTheQuery() {
        ConfigSetting<?> general = leaf(String.class, "value");
        ConfigAPI api = mock(ConfigAPI.class);
        doReturn(general).when(api).getConfig("general");

        JsonObject result = parse(new ConfigTreeResource(api).read("bot://config/tree?path=general"));

        assertEquals("general", result.get("path").getAsString());
        assertEquals("string", result.get("type").getAsString());
        assertEquals("value", result.get("current_value").getAsString());
    }

    @Test
    void readsAPathFromTheUri() {
        ConfigSetting<?> general = leaf(String.class, "value");
        ConfigAPI api = mock(ConfigAPI.class);
        doReturn(general).when(api).getConfig("general.safety");

        JsonObject result = parse(new ConfigTreeResource(api)
                .read("bot://config/tree/general.safety?ignored=true"));

        assertEquals("general.safety", result.get("path").getAsString());
    }

    @Test
    void reportsAMissingPath() {
        ConfigAPI api = mock(ConfigAPI.class);
        doReturn(null).when(api).getConfig("nope");

        JsonObject result = parse(new ConfigTreeResource(api).read("bot://config/tree?path=nope"));

        assertTrue(result.get("error").getAsString().contains("nope"));
    }

    @Test
    void describesAnEnumValue() {
        ConfigSetting<?> setting = leaf(TestEnum.class, TestEnum.SECOND);
        ConfigAPI api = mock(ConfigAPI.class);
        doReturn(setting).when(api).getConfig("enum");

        JsonObject result = parse(new ConfigTreeResource(api).read("bot://config/tree?path=enum"));

        assertEquals("enum (TestEnum)", result.get("type").getAsString());
        assertEquals(2, result.getAsJsonArray("allowed_values").size());
    }

    @Test
    void describesTheNumericConstraints() {
        ConfigSetting<?> setting = leaf(Integer.class, 10);
        when(setting.getMetadata("min")).thenReturn(0);
        when(setting.getMetadata("max")).thenReturn(100);
        when(setting.getMetadata("step")).thenReturn(5);
        when(setting.getDescription()).thenReturn("A number");

        ConfigAPI api = mock(ConfigAPI.class);
        doReturn(setting).when(api).getConfig("number");

        JsonObject result = parse(new ConfigTreeResource(api).read("bot://config/tree?path=number"));
        JsonObject constraints = result.getAsJsonObject("constraints");

        assertEquals("int", result.get("type").getAsString());
        assertEquals("A number", result.get("description").getAsString());
        assertEquals(0.0, constraints.get("min").getAsDouble());
        assertEquals(100.0, constraints.get("max").getAsDouble());
        assertEquals(5.0, constraints.get("step").getAsDouble());
    }

    @Test
    void omitsTheConstraintsWhenThereAreNone() {
        ConfigSetting<?> setting = leaf(Long.class, 10L);
        ConfigAPI api = mock(ConfigAPI.class);
        doReturn(setting).when(api).getConfig("number");

        JsonObject result = parse(new ConfigTreeResource(api).read("bot://config/tree?path=number"));

        assertFalse(result.has("constraints"));
        assertEquals("long", result.get("type").getAsString());
    }

    @Test
    void listsTheTypesOfTheValues() {
        ConfigSetting<?> doubleValue = leaf(double.class, 1.5);
        ConfigSetting<?> floatValue = leaf(Float.class, 1.5f);
        ConfigSetting<?> booleanValue = leaf(boolean.class, true);
        ConfigSetting<?> charValue = leaf(char.class, 'a');
        ConfigSetting<?> other = leaf(Object.class, "x");

        ConfigAPI api = mock(ConfigAPI.class);
        doReturn(doubleValue).when(api).getConfig("a");
        doReturn(floatValue).when(api).getConfig("b");
        doReturn(booleanValue).when(api).getConfig("c");
        doReturn(charValue).when(api).getConfig("d");
        doReturn(other).when(api).getConfig("e");

        ConfigTreeResource resource = new ConfigTreeResource(api);

        assertEquals("double", parse(resource.read("bot://config/tree?path=a")).get("type").getAsString());
        assertEquals("float", parse(resource.read("bot://config/tree?path=b")).get("type").getAsString());
        assertEquals("boolean", parse(resource.read("bot://config/tree?path=c")).get("type").getAsString());
        assertEquals("char", parse(resource.read("bot://config/tree?path=d")).get("type").getAsString());
        assertEquals("Object", parse(resource.read("bot://config/tree?path=e")).get("type").getAsString());
    }

    @Test
    void truncatesVeryLongChildLists() {
        Map<String, ConfigSetting<?>> children = new LinkedHashMap<>();
        for (int i = 0; i < 205; i++) {
            children.put("child" + i, leaf(String.class, "v"));
        }

        ConfigAPI api = mock(ConfigAPI.class);
        ConfigSetting.Parent<?> root = parent(children);
        doReturn(root).when(api).getConfigRoot();

        JsonObject result = parse(new ConfigTreeResource(api).read("bot://config/tree"));

        assertEquals(205, result.get("child_count").getAsInt());
        assertEquals(201, result.getAsJsonArray("children").size());
        JsonObject last = result.getAsJsonArray("children").get(200).getAsJsonObject();
        assertTrue(last.get("truncated").getAsBoolean());
        assertEquals(205, last.get("total").getAsInt());
    }

    @Test
    void showsTheChildCountOfASubMenu() {
        Map<String, ConfigSetting<?>> sub = new LinkedHashMap<>();
        sub.put("one", leaf(String.class, "v"));
        Map<String, ConfigSetting<?>> children = new LinkedHashMap<>();
        children.put("sub", parent(sub));

        ConfigAPI api = mock(ConfigAPI.class);
        ConfigSetting.Parent<?> root = parent(children);
        doReturn(root).when(api).getConfigRoot();

        JsonObject item = parse(new ConfigTreeResource(api).read("bot://config/tree"))
                .getAsJsonArray("children").get(0).getAsJsonObject();

        assertEquals(1, item.get("child_count").getAsInt());
    }

    private enum TestEnum {
        FIRST, SECOND
    }
}
