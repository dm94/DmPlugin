package com.deeme.tasks.mcp.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class PeekResourceTest {

    private static JsonObject read(String uri) {
        return JsonParser.parseString(new PeekResource().read(uri)).getAsJsonObject();
    }

    @Test
    void rejectsARequestWithoutAddress() {
        assertEquals("Missing or invalid 'address'", read("bot://peek").get("error").getAsString());
        assertEquals("Missing or invalid 'address'", read("bot://peek?address=zzz").get("error").getAsString());
        assertEquals("Missing or invalid 'address'", read("bot://peek?address=").get("error").getAsString());
    }

    @Test
    void rejectsARequestWithoutOffsets() {
        JsonObject json = read("bot://peek?address=0x1234");

        assertEquals("0x1234", json.get("address").getAsString());
        assertTrue(json.get("error").getAsString().contains("offsets"));
    }
}
