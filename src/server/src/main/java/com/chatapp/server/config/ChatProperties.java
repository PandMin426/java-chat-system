package com.chatapp.server.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("chat")
public record ChatProperties(@DefaultValue("9999") int port) {
    public ChatProperties {
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("chat.port must be between 1 and 65535");
        }
    }
}
