package com.chatapp.server;

import com.chatapp.server.config.ChatProperties;
import com.chatapp.server.config.LlmProperties;
import com.chatapp.server.config.SmtpProperties;
import com.chatapp.server.net.ChatServer;
import com.chatapp.server.net.Dispatcher;
import com.chatapp.server.repository.DatabaseConnectionCheck;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableConfigurationProperties({ChatProperties.class, SmtpProperties.class, LlmProperties.class})
public class ServerApp {
    public static void main(String[] args) {
        SpringApplication.run(ServerApp.class, args);
    }

    @Bean
    ChatServer chatServer(ChatProperties properties, Dispatcher dispatcher,
                          DatabaseConnectionCheck database) {
        return new ChatServer(properties.port(), dispatcher, database::verify);
    }
}
