package com.chatapp.common.protocol;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JsonCodecTest {
    @Test
    void keepsUtf8AndEscapesLineBreaksInEachFrame() throws Exception {
        String content = "Tiếng Việt\nnext line";
        Request request = new Request("TEST", Long.MAX_VALUE,
                JsonCodec.readJson(JsonCodec.encode(Map.of("text", content))));

        byte[] encoded = JsonCodec.encode(request);
        assertFalse(new String(encoded, StandardCharsets.UTF_8).contains("\n"));
        Request decoded = JsonCodec.decodeRequest(encoded);
        assertEquals(Long.MAX_VALUE, decoded.reqId());
        assertEquals(content, decoded.payload().get("text").asText());
    }

    @Test
    void encodesDistinctResponseAndPushShapes() throws Exception {
        Request request = decode("{\"type\":\"TEST\",\"reqId\":1,\"payload\":{}}");
        JsonNode success = JsonCodec.readJson(JsonCodec.encode(Response.success(request)));
        assertEquals("TEST", success.path("type").asText());
        assertEquals(1, success.path("reqId").asLong());
        assertTrue(success.path("ok").asBoolean());
        assertTrue(success.path("payload").isObject());
        assertFalse(success.has("error"));

        Response failure = Response.failure(request, new ErrorInfo(ErrorCode.VALIDATION, "Invalid", "username"));
        JsonNode failureJson = JsonCodec.readJson(JsonCodec.encode(failure));
        assertFalse(failureJson.path("ok").asBoolean());
        assertFalse(failureJson.has("payload"));
        assertEquals("VALIDATION", failureJson.at("/error/code").asText());
        assertEquals("username", failureJson.at("/error/field").asText());

        JsonNode push = JsonCodec.readJson(JsonCodec.encode(new Push("FORCE_LOGOUT", Map.of("reason", "REPLACED"))));
        assertFalse(push.has("reqId"));
        assertEquals("REPLACED", push.at("/payload/reason").asText());
    }

    @Test
    void recoversIdentityForRejectableFramesAndRefusesAmbiguousIdentity() {
        assertEquals(3, invalid("{\"type\":\"TEST\",\"reqId\":3,\"payload\":{\"x\":1,\"x\":2}}").request().reqId());
        assertEquals(5, invalid("{\"type\":\"TEST\",\"reqId\":5,\"payload\":[").request().reqId());
        assertEquals(7, invalid("{\"type\":\"TEST\",\"reqId\":7,\"payload\":{},\"extra\":1}").request().reqId());
        assertNull(invalid("{\"type\":\"TEST\",\"reqId\":1,\"reqId\":2,\"payload\":{}}").request());
        assertNull(invalid("{\"type\":\"TEST\",\"reqId\":0,\"payload\":{}}").request());
        assertNull(invalid("{\"type\":\"TEST\",\"reqId\":9223372036854775808,\"payload\":{}}").request());
        assertNull(invalid("{\"type\":\"TEST\",\"reqId\":1,\"reqId\":9223372036854775808,\"payload\":{}}").request());
        assertNull(invalid("{\"type\":\"TEST\",\"reqId\":1.0,\"payload\":{}}").request());
    }

    private static JsonCodec.InvalidRequest invalid(String json) {
        return assertThrows(JsonCodec.InvalidRequest.class, () -> decode(json));
    }

    private static Request decode(String json) throws JsonCodec.InvalidRequest {
        return JsonCodec.decodeRequest(json.getBytes(StandardCharsets.UTF_8));
    }
}
