package com.deeme.tasks.mcp.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.deeme.tasks.mcp.resources.McpResource;
import com.deeme.tasks.mcp.tools.McpTool;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class McpProtocolDispatchTest {

    private static JsonObject parse(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    private static McpProtocol protocol() {
        return new McpProtocol("test-server", "1.0");
    }

    @Test
    void listsToolsWithTheirSchema() {
        McpProtocol protocol = protocol();
        protocol.registerTool(new CapturingTool("one"));
        protocol.registerTool(new CapturingTool("two"));

        JsonArray tools = parse(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\"}"))
                .getAsJsonObject("result").getAsJsonArray("tools");

        assertEquals(2, tools.size());
        assertEquals("one", tools.get(0).getAsJsonObject().get("name").getAsString());
        assertEquals("description of one", tools.get(0).getAsJsonObject().get("description").getAsString());
        assertTrue(tools.get(0).getAsJsonObject().has("inputSchema"));
    }

    @Test
    void resolvesResourceSubPathsAndQueryStrings() {
        McpProtocol protocol = protocol();
        RecordingResource resource = new RecordingResource("bot://inspect");
        protocol.registerResource(resource);

        JsonObject withQuery = parse(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"resources/read\","
                        + "\"params\":{\"uri\":\"bot://inspect?address=0x1\"}}"));
        assertNotNull(withQuery.getAsJsonObject("result"));
        assertEquals("bot://inspect?address=0x1", resource.lastUri);

        JsonObject withPath = parse(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"resources/read\","
                        + "\"params\":{\"uri\":\"bot://inspect/extra\"}}"));
        assertNotNull(withPath.getAsJsonObject("result"));
        assertEquals("bot://inspect/extra", resource.lastUri);
    }

    @Test
    void doesNotResolveSiblingUrisThatOnlyShareThePrefix() {
        McpProtocol protocol = protocol();
        protocol.registerResource(new RecordingResource("bot://inspect"));

        JsonObject response = parse(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"resources/read\","
                        + "\"params\":{\"uri\":\"bot://inspection\"}}"));

        assertEquals(-32602, response.getAsJsonObject("error").get("code").getAsInt());
    }

    @Test
    void includesTheMimeTypeOfResources() {
        McpProtocol protocol = protocol();
        protocol.registerResource(new RecordingResource("bot://inspect"));

        JsonObject entry = parse(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"resources/list\"}"))
                .getAsJsonObject("result").getAsJsonArray("resources").get(0).getAsJsonObject();

        assertEquals("application/json", entry.get("mimeType").getAsString());
    }

    @Test
    void convertsToolArgumentsToJavaValues() {
        McpProtocol protocol = protocol();
        CapturingTool tool = new CapturingTool("echo");
        protocol.registerTool(tool);

        String request = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\","
                + "\"params\":{\"name\":\"echo\",\"arguments\":{"
                + "\"text\":\"value\",\"whole\":5,\"decimal\":1.5,\"flag\":true,"
                + "\"array\":[1,\"two\"],\"object\":{\"inner\":3},\"missing\":null}}}";
        parse(protocol.handleMessage(request));

        Map<String, Object> args = tool.lastArgs;
        assertEquals("value", args.get("text"));
        assertEquals(5L, args.get("whole"));
        assertEquals(1.5, args.get("decimal"));
        assertEquals(true, args.get("flag"));
        assertTrue(args.get("array") instanceof List);
        assertEquals(1L, ((List<?>) args.get("array")).get(0));
        assertEquals("two", ((List<?>) args.get("array")).get(1));
        assertTrue(args.get("object") instanceof Map);
        assertEquals(3L, ((Map<?, ?>) args.get("object")).get("inner"));
        assertTrue(args.containsKey("missing"));
        assertEquals(null, args.get("missing"));
    }

    @Test
    void treatsCallsWithoutArgumentsAsEmptyArguments() {
        McpProtocol protocol = protocol();
        CapturingTool tool = new CapturingTool("echo");
        protocol.registerTool(tool);

        parse(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\",\"params\":{\"name\":\"echo\"}}"));

        assertTrue(tool.lastArgs.isEmpty());
    }

    @Test
    void acceptsTheInitializedNotification() {
        McpProtocol protocol = protocol();

        assertEquals("", protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}"));
    }

    @Test
    void toleratesANullBroadcaster() {
        McpProtocol protocol = protocol();
        protocol.setBroadcaster(null);

        protocol.notifyResourceUpdated("bot://inspect");
    }

    @Test
    void reportsMissingResourceUrisAndKeepsTheId() {
        JsonObject response = parse(protocol().handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":\"abc\",\"method\":\"resources/read\",\"params\":{}}"));

        assertEquals("2.0", response.get("jsonrpc").getAsString());
        assertEquals("abc", response.get("id").getAsString());
        assertEquals(-32602, response.getAsJsonObject("error").get("code").getAsInt());
    }

    private static final class RecordingResource implements McpResource {
        private final String uri;
        private String lastUri;

        private RecordingResource(String uri) {
            this.uri = uri;
        }

        @Override
        public String getUri() {
            return uri;
        }

        @Override
        public String getName() {
            return "recording";
        }

        @Override
        public String getDescription() {
            return "records the read uri";
        }

        @Override
        public String read(String requestedUri) {
            this.lastUri = requestedUri;
            return "content";
        }
    }

    private static final class CapturingTool implements McpTool {
        private final String name;
        private Map<String, Object> lastArgs = java.util.Collections.emptyMap();

        private CapturingTool(String name) {
            this.name = name;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public String getDescription() {
            return "description of " + name;
        }

        @Override
        public JsonObject getInputSchema() {
            JsonObject schema = new JsonObject();
            schema.addProperty("type", "object");
            return schema;
        }

        @Override
        public String call(Map<String, Object> args) {
            this.lastArgs = args;
            return "ok";
        }
    }
}
