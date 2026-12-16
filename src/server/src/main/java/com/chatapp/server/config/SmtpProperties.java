package com.chatapp.server.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** SMTP account for RESET_PASSWORD mail; user and password stay only in the local config.properties. */
@ConfigurationProperties("smtp")
public record SmtpProperties(@DefaultValue("smtp.gmail.com") String host, @DefaultValue("587") int port,
                             String user, String password) {
    public boolean configured() {
        return host != null && !host.isBlank() && user != null && !user.isBlank()
                && password != null && !password.isBlank();
    }
}
