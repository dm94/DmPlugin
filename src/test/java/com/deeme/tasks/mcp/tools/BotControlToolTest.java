package com.deeme.tasks.mcp.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.managers.BotAPI;

class BotControlToolTest {

    private static BotAPI statefulBot(boolean running) {
        BotAPI bot = mock(BotAPI.class);
        AtomicBoolean state = new AtomicBoolean(running);
        when(bot.isRunning()).thenAnswer(invocation -> state.get());
        doAnswer(invocation -> {
            state.set(invocation.getArgument(0));
            return null;
        }).when(bot).setRunning(org.mockito.ArgumentMatchers.anyBoolean());
        return bot;
    }

    private static JsonObject call(BotAPI bot) {
        return JsonParser.parseString(new BotControlTool(bot).call(Collections.emptyMap())).getAsJsonObject();
    }

    @Test
    void pausesARunningBot() {
        JsonObject json = call(statefulBot(true));

        assertEquals("running", json.get("previous_state").getAsString());
        assertEquals("paused", json.get("current_state").getAsString());
    }

    @Test
    void resumesAPausedBot() {
        JsonObject json = call(statefulBot(false));

        assertEquals("paused", json.get("previous_state").getAsString());
        assertEquals("running", json.get("current_state").getAsString());
    }

    @Test
    void describesItself() {
        BotControlTool tool = new BotControlTool(mock(BotAPI.class));

        assertEquals("toggle_pause", tool.getName());
        assertEquals("object", tool.getInputSchema().get("type").getAsString());
    }
}
