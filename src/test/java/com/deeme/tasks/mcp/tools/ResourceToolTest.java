package com.deeme.tasks.mcp.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.deeme.tasks.mcp.resources.McpResource;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class ResourceToolTest {

    private static McpResource resource(String uri, String payload) {
        McpResource res = mock(McpResource.class);
        when(res.getUri()).thenReturn(uri);
        when(res.getName()).thenReturn("Name of " + uri);
        when(res.getDescription()).thenReturn("Description of " + uri);
        when(res.read(org.mockito.ArgumentMatchers.anyString())).thenReturn(payload);
        return res;
    }

    private static Map<String, McpResource> registry() {
        Map<String, McpResource> map = new LinkedHashMap<>();
        map.put("mcp://hero", resource("mcp://hero", "{\"ok\":1}"));
        map.put("mcp://entities", resource("mcp://entities", "{\"ok\":2}"));
        return map;
    }

    @Test
    void describesItself() {
        ResourceTool tool = new ResourceTool(registry());

        assertEquals("resource", tool.getName());
        assertTrue(tool.getDescription().contains("list"));
        assertEquals("object", tool.getInputSchema().get("type").getAsString());
    }

    @Test
    void listReturnsEveryResource() throws Exception {
        JsonObject result = JsonParser
                .parseString(new ResourceTool(registry()).call(Collections.singletonMap("action", "list")))
                .getAsJsonObject();

        assertEquals(2, result.getAsJsonArray("resources").size());
        assertEquals("mcp://hero", result.getAsJsonArray("resources").get(0).getAsJsonObject()
                .get("uri").getAsString());
    }

    @Test
    void readDelegatesToTheExactUri() throws Exception {
        Map<String, Object> args = new HashMap<>();
        args.put("action", "read");
        args.put("uri", "mcp://hero");

        assertEquals("{\"ok\":1}", new ResourceTool(registry()).call(args));
    }

    @Test
    void readDelegatesToAPrefixUri() throws Exception {
        Map<String, Object> args = new HashMap<>();
        args.put("action", "read");
        args.put("uri", "mcp://entities?type=npcs");

        assertEquals("{\"ok\":2}", new ResourceTool(registry()).call(args));
    }

    @Test
    void readRejectsAnUnknownUri() {
        Map<String, Object> args = new HashMap<>();
        args.put("action", "read");
        args.put("uri", "mcp://unknown");

        assertThrows(IllegalArgumentException.class, () -> new ResourceTool(registry()).call(args));
    }

    @Test
    void missingAndUnknownActionsAreRejected() {
        ResourceTool tool = new ResourceTool(registry());

        assertThrows(IllegalArgumentException.class, () -> tool.call(Collections.emptyMap()));
        assertThrows(IllegalArgumentException.class,
                () -> tool.call(Collections.singletonMap("action", "delete")));
        assertThrows(IllegalArgumentException.class,
                () -> tool.call(Collections.singletonMap("action", "read")));
    }
}
