package com.deeme.tasks.mcp.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.config.ConfigSetting;
import eu.darkbot.api.game.enums.PetGear;
import eu.darkbot.api.managers.ConfigAPI;

class SetConfigToolTest {

    @SuppressWarnings("unchecked")
    private static ConfigSetting<Object> setting(Class<?> type, Object current) {
        ConfigSetting<Object> setting = mock(ConfigSetting.class);
        when(setting.getType()).thenAnswer(invocation -> type);
        when(setting.getValue()).thenReturn(current);
        return setting;
    }

    private static JsonObject call(ConfigAPI api, String path, Object value) {
        Map<String, Object> args = new HashMap<>();
        args.put("path", path);
        args.put("value", value);
        return JsonParser.parseString(new SetConfigTool(api).call(args)).getAsJsonObject();
    }

    @Test
    void describesItself() {
        SetConfigTool tool = new SetConfigTool(mock(ConfigAPI.class));

        assertEquals("set_config", tool.getName());
        assertTrue(tool.getDescription().contains("dot-separated"));
        assertTrue(tool.getInputSchema().getAsJsonObject("properties").has("path"));
    }

    @Test
    void updatesAStringSetting() {
        ConfigAPI api = mock(ConfigAPI.class);
        ConfigSetting<Object> setting = setting(String.class, "old");
        doReturn(setting).when(api).getConfig("general.ship_name");

        JsonObject result = call(api, "general.ship_name", "new");

        assertEquals("String", result.get("type").getAsString());
        assertEquals("new", result.get("new_value").getAsString());
        assertEquals("old", result.get("previous_value").getAsString());
        verify(setting).setValue("new");
    }

    @Test
    void updatesABooleanSetting() {
        ConfigAPI api = mock(ConfigAPI.class);
        ConfigSetting<Object> setting = setting(Boolean.class, false);
        doReturn(setting).when(api).getConfig("general.auto");

        call(api, "general.auto", "true");

        verify(setting).setValue(true);
    }

    @Test
    void updatesNumericSettings() {
        ConfigAPI api = mock(ConfigAPI.class);
        ConfigSetting<Object> integer = setting(Integer.class, 1);
        ConfigSetting<Object> longer = setting(Long.class, 1L);
        ConfigSetting<Object> doubler = setting(Double.class, 1.0);
        ConfigSetting<Object> floater = setting(Float.class, 1f);
        doReturn(integer).when(api).getConfig("a");
        doReturn(longer).when(api).getConfig("b");
        doReturn(doubler).when(api).getConfig("c");
        doReturn(floater).when(api).getConfig("d");

        call(api, "a", "12");
        call(api, "b", "13");
        call(api, "c", "14.5");
        call(api, "d", "15.5");

        verify(integer).setValue(12);
        verify(longer).setValue(13L);
        verify(doubler).setValue(14.5);
        verify(floater).setValue(15.5f);
    }

    @Test
    void updatesAnEnumSetting() {
        ConfigAPI api = mock(ConfigAPI.class);
        ConfigSetting<Object> setting = setting(PetGear.class, PetGear.PASSIVE);
        doReturn(setting).when(api).getConfig("pet.gear");

        call(api, "pet.gear", "LOOTER");

        verify(setting).setValue(PetGear.LOOTER);
    }

    @Test
    void keepsAValueThatAlreadyHasTheRightType() {
        ConfigAPI api = mock(ConfigAPI.class);
        ConfigSetting<Object> setting = setting(String.class, "old");
        doReturn(setting).when(api).getConfig("x");

        call(api, "x", "already-a-string");

        verify(setting).setValue("already-a-string");
    }

    @Test
    void unknownPathIsAnError() {
        ConfigAPI api = mock(ConfigAPI.class);
        doReturn(null).when(api).getConfig("missing");

        assertTrue(call(api, "missing", "1").get("error").getAsString().contains("not found"));
    }

    @Test
    void missingParametersAreErrors() {
        SetConfigTool tool = new SetConfigTool(mock(ConfigAPI.class));

        assertTrue(JsonParser.parseString(tool.call(Collections.emptyMap())).getAsJsonObject()
                .get("error").getAsString().contains("path"));
        assertTrue(JsonParser.parseString(tool.call(Collections.singletonMap("path", "a")))
                .getAsJsonObject().get("error").getAsString().contains("value"));
    }

    @Test
    void aBadValueIsReported() {
        ConfigAPI api = mock(ConfigAPI.class);
        ConfigSetting<Object> setting = setting(Integer.class, 1);
        doReturn(setting).when(api).getConfig("num");

        JsonObject result = call(api, "num", "not-a-number");

        assertTrue(result.get("error").getAsString().contains("Invalid value"));
    }

    @Test
    void anUnsupportedTypeIsReported() {
        ConfigAPI api = mock(ConfigAPI.class);
        ConfigSetting<Object> setting = setting(StringBuilder.class, null);
        doReturn(setting).when(api).getConfig("weird");
        Map<String, Object> args = new HashMap<>();
        args.put("path", "weird");
        args.put("value", "value");

        JsonObject result = JsonParser
                .parseString(new SetConfigTool(api).call(args)).getAsJsonObject();

        assertTrue(result.get("error").getAsString().contains("Invalid value"));
    }
}
