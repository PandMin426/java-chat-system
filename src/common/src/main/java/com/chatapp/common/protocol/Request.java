package com.chatapp.common.protocol;

import com.fasterxml.jackson.databind.JsonNode;

public record Request(String type, long reqId, JsonNode payload) {
}
