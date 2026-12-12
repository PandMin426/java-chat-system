package com.chatapp.common.protocol;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record Response(String type, long reqId, boolean ok, Object payload, ErrorInfo error) {
    public static Response success(Request request, Object payload) {
        return new Response(request.type(), request.reqId(), true, payload, null);
    }

    public static Response success(Request request) {
        return success(request, Map.of());
    }

    public static Response failure(Request request, ErrorCode code, String message) {
        return failure(request, new ErrorInfo(code, message, null));
    }

    public static Response failure(Request request, ErrorInfo error) {
        return new Response(request.type(), request.reqId(), false, null, error);
    }
}
