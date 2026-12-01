package com.chatapp.common.protocol;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorInfo(ErrorCode code, String message, String field) {
}
