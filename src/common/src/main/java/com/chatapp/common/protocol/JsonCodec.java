package com.chatapp.common.protocol;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;

public final class JsonCodec {
    private static final JsonMapper MAPPER = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private JsonCodec() {
    }

    public static byte[] encode(Object value) {
        try {
            return MAPPER.writeValueAsBytes(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Cannot encode protocol message", exception);
        }
    }

    public static JsonNode readJson(byte[] bytes) throws IOException {
        return MAPPER.readTree(utf8(bytes));
    }

    public static Request decodeRequest(byte[] bytes) throws InvalidRequest {
        String json;
        try {
            json = utf8(bytes);
        } catch (CharacterCodingException exception) {
            throw new InvalidRequest(null);
        }

        JsonNode root;
        try {
            root = MAPPER.readTree(json);
        } catch (JsonProcessingException exception) {
            throw new InvalidRequest(recoverIdentity(json));
        }

        if (root == null || !root.isObject()) {
            throw new InvalidRequest(null);
        }

        JsonNode type = root.path("type");
        JsonNode id = root.path("reqId");
        if (!type.isTextual() || type.textValue().isBlank() || !validId(id)) {
            throw new InvalidRequest(null);
        }

        JsonNode payload = root.path("payload");
        Request request = new Request(type.textValue(), id.longValue(), payload);
        if (root.size() != 3 || !payload.isObject()) {
            throw new InvalidRequest(request);
        }
        return request;
    }

    private static String utf8(byte[] bytes) throws CharacterCodingException {
        return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
    }

    private static boolean validId(JsonNode node) {
        return node.isIntegralNumber() && node.canConvertToLong() && node.longValue() > 0;
    }

    private static Request recoverIdentity(String json) {
        String type = null;
        Long id = null;
        try (JsonParser parser = MAPPER.createParser(json)) {
            if (parser.nextToken() != JsonToken.START_OBJECT) {
                return null;
            }
            while (parser.nextToken() == JsonToken.FIELD_NAME) {
                String field = parser.currentName();
                JsonToken value = parser.nextToken();
                if ("type".equals(field)) {
                    if (value != JsonToken.VALUE_STRING || parser.getText().isBlank()
                            || (type != null && !type.equals(parser.getText()))) {
                        return null;
                    }
                    type = parser.getText();
                } else if ("reqId".equals(field)) {
                    if (value != JsonToken.VALUE_NUMBER_INT) {
                        return null;
                    }
                    BigInteger number = parser.getBigIntegerValue();
                    if (number.signum() <= 0 || number.bitLength() > 63) {
                        return null;
                    }
                    long candidate = number.longValue();
                    if (id != null && id != candidate) {
                        return null;
                    }
                    id = candidate;
                }
                parser.skipChildren();
            }
        } catch (IOException ignored) {
            // A malformed payload can follow a complete request identity.
        }
        return type == null || id == null ? null : new Request(type, id, null);
    }

    public static final class InvalidRequest extends Exception {
        private final Request request;

        private InvalidRequest(Request request) {
            super("Invalid request frame");
            this.request = request;
        }

        public Request request() {
            return request;
        }
    }
}
