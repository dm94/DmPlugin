package com.deeme.tasks.mcp.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import eu.darkbot.api.managers.RepairAPI;

class ResetDeathsToolTest {

    @Test
    void resetsTheDeathsAndReportsThePreviousAmount() {
        RepairAPI repair = mock(RepairAPI.class);
        when(repair.getDeathAmount()).thenReturn(3, 0);

        String response = new ResetDeathsTool(repair).call(Collections.emptyMap());

        verify(repair, times(1)).resetDeaths();
        JsonObject json = JsonParser.parseString(response).getAsJsonObject();
        assertEquals(3, json.get("previous_deaths").getAsInt());
        assertEquals(0, json.get("current_deaths").getAsInt());
    }

    @Test
    void describesItself() {
        ResetDeathsTool tool = new ResetDeathsTool(mock(RepairAPI.class));

        assertEquals("reset_deaths", tool.getName());
        assertTrue(tool.getDescription().contains("death"));
        assertEquals("object", tool.getInputSchema().get("type").getAsString());
    }
}
