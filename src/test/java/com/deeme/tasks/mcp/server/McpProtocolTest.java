package com.deeme.tasks.mcp.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import com.deeme.tasks.mcp.resources.McpResource;
import com.deeme.tasks.mcp.tools.McpTool;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

class McpProtocolTest {

    private static JsonObject parse(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    private static int errorCode(String response) {
        return parse(response).getAsJsonObject("error").get("code").getAsInt();
    }

    private static McpProtocol protocol() {
        return new McpProtocol("test-server", "1.0");
    }

    @Test
    void rejectsMalformedJson() {
        assertEquals(-32700, errorCode(protocol().handleMessage("not json")));
    }

    @Test
    void rejectsRequestsWithoutJsonRpcVersion() {
        assertEquals(-32700, errorCode(protocol().handleMessage("[]")));
        assertEquals(-32600, errorCode(protocol().handleMessage("{\"id\":1}")));
    }

    @Test
    void rejectsRequestsWithoutMethod() {
        assertEquals(-32600, errorCode(
                protocol().handleMessage("{\"jsonrpc\":\"2.0\",\"id\":1}")));
    }

    @Test
    void answersPing() {
        JsonObject response = parse(protocol()
                .handleMessage("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}"));

        assertEquals(1, response.get("id").getAsInt());
        assertEquals(0, response.getAsJsonObject("result").size());
    }

    @Test
    void reportsUnknownMethods() {
        String response = protocol()
                .handleMessage("{\"jsonrpc\":\"2.0\",\"id\":\"abc\",\"method\":\"nope\"}");

        assertEquals(-32601, errorCode(response));
        assertEquals("abc", parse(response).get("id").getAsString());
        assertTrue(parse(response).getAsJsonObject("error").get("message").getAsString()
                .contains("Method not found"));
    }

    @Test
    void silentlyDropsNotifications() {
        assertEquals("", protocol().handleMessage("{\"jsonrpc\":\"2.0\",\"method\":\"nope\"}"));
    }

    @Test
    void initializeAdvertisesServerInfo() {
        JsonObject result = parse(protocol().handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{}}"))
                .getAsJsonObject("result");

        assertEquals("2025-03-26", result.get("protocolVersion").getAsString());
        assertEquals("test-server", result.getAsJsonObject("serverInfo").get("name").getAsString());
        assertEquals("1.0", result.getAsJsonObject("serverInfo").get("version").getAsString());
        assertTrue(result.getAsJsonObject("capabilities").has("resources"));
        assertTrue(result.getAsJsonObject("capabilities").has("tools"));
    }

    @Test
    void listsAndReadsRegisteredResources() {
        McpProtocol protocol = protocol();
        protocol.registerResource(new StubResource("bot://test", "content"));

        JsonObject list = parse(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"resources/list\"}"));
        assertEquals(1, list.getAsJsonObject("result").getAsJsonArray("resources").size());
        assertEquals("bot://test",
                list.getAsJsonObject("result").getAsJsonArray("resources").get(0)
                        .getAsJsonObject().get("uri").getAsString());

        JsonObject read = parse(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"resources/read\",\"params\":{\"uri\":\"bot://test\"}}"));
        assertEquals("content",
                read.getAsJsonObject("result").getAsJsonArray("contents").get(0)
                        .getAsJsonObject().get("text").getAsString());
    }

    @Test
    void rejectsUnknownResources() {
        McpProtocol protocol = protocol();
        protocol.registerResource(new StubResource("bot://test", "content"));

        assertEquals(-32602, errorCode(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"resources/read\",\"params\":{}}")));
        assertEquals(-32602, errorCode(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"resources/read\",\"params\":{\"uri\":\"bot://other\"}}")));
        assertEquals(-32602, errorCode(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"resources/subscribe\",\"params\":{\"uri\":\"bot://other\"}}")));
    }

    @Test
    void subscribesAndUnsubscribesKnownResources() {
        McpProtocol protocol = protocol();
        protocol.registerResource(new StubResource("bot://test", "content"));

        JsonObject subscribe = parse(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"resources/subscribe\",\"params\":{\"uri\":\"bot://test\"}}"));
        assertNotNull(subscribe.getAsJsonObject("result"));

        JsonObject unsubscribe = parse(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"resources/unsubscribe\",\"params\":{\"uri\":\"bot://test\"}}"));
        assertNotNull(unsubscribe.getAsJsonObject("result"));
    }

    @Test
    void callsRegisteredTools() {
        McpProtocol protocol = protocol();
        protocol.registerTool(new StubTool("echo", "ok"));

        JsonObject result = parse(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\","
                        + "\"params\":{\"name\":\"echo\",\"arguments\":{\"value\":1}}}"))
                .getAsJsonObject("result");

        assertEquals("ok", result.getAsJsonArray("content").get(0)
                .getAsJsonObject().get("text").getAsString());
    }

    @Test
    void reportsToolFailuresAndUnknownTools() {
        McpProtocol protocol = protocol();
        protocol.registerTool(new ThrowingTool());

        assertEquals(-32602, errorCode(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\",\"params\":{\"name\":\"missing\"}}")));
        assertEquals(-32602, errorCode(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/call\",\"params\":{}}")));
        assertEquals(-32603, errorCode(protocol.handleMessage(
                "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/call\",\"params\":{\"name\":\"boom\"}}")));
    }

    @Test
    void broadcastsResourceUpdates() {
        McpProtocol protocol = protocol();
        AtomicReference<String> broadcast = new AtomicReference<>();
        protocol.setBroadcaster(broadcast::set);

        protocol.notifyResourceUpdated("bot://test");

        assertNotNull(broadcast.get());
        JsonObject notification = parse(broadcast.get());
        assertEquals("notifications/resources/updated", notification.get("method").getAsString());
        assertEquals("bot://test", notification.getAsJsonObject("params").get("uri").getAsString());
    }

    private static final class StubResource implements McpResource {
        private final String uri;
        private final String content;

        private StubResource(String uri, String content) {
            this.uri = uri;
            this.content = content;
        }

        @Override
        public String getUri() {
            return uri;
        }

        @Override
        public String getName() {
            return "test";
        }

        @Override
        public String getDescription() {
            return "test resource";
        }

        @Override
        public String read(String requestedUri) {
            return content;
        }
    }

    private static final class StubTool implements McpTool {
        private final String name;
        private final String response;

        private StubTool(String name, String response) {
            this.name = name;
            this.response = response;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public String getDescription() {
            return "test tool";
        }

        @Override
        public JsonObject getInputSchema() {
            return new JsonObject();
        }

        @Override
        public String call(Map<String, Object> args) {
            return response;
        }
    }

    private static final class ThrowingTool implements McpTool {
        @Override
        public String getName() {
            return "boom";
        }

        @Override
        public String getDescription() {
            return "always fails";
        }

        @Override
        public JsonObject getInputSchema() {
            return new JsonObject();
        }

        @Override
        public String call(Map<String, Object> args) throws Exception {
            throw new Exception("failure");
        }
    }
}
