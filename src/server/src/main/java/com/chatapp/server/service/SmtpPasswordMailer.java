package com.chatapp.server.service;

import com.chatapp.server.config.SmtpProperties;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.springframework.stereotype.Component;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

@Component
public class SmtpPasswordMailer implements PasswordMailer {
    private static final String TIMEOUT_MS = "10000";

    private final SmtpProperties smtp;

    public SmtpPasswordMailer(SmtpProperties smtp) {
        this.smtp = smtp;
    }

    @Override
    public void sendNewPassword(String email, String fullName, String username, String password) {
        if (!smtp.configured()) {
            throw new Unavailable("smtp.user and smtp.password are not configured", null);
        }
        Properties properties = new Properties();
        properties.put("mail.smtp.host", smtp.host());
        properties.put("mail.smtp.port", String.valueOf(smtp.port()));
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.starttls.enable", "true");
        properties.put("mail.smtp.starttls.required", "true");
        properties.put("mail.smtp.connectiontimeout", TIMEOUT_MS);
        properties.put("mail.smtp.timeout", TIMEOUT_MS);
        properties.put("mail.smtp.writetimeout", TIMEOUT_MS);
        try {
            MimeMessage message = new MimeMessage(Session.getInstance(properties));
            message.setFrom(new InternetAddress(smtp.user(), "Java Chat", StandardCharsets.UTF_8.name()));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(email, true));
            message.setSubject("Java Chat - Mật khẩu mới", StandardCharsets.UTF_8.name());
            message.setText("""
                    Xin chào %s,

                    Mật khẩu mới để đăng nhập Java Chat với tên đăng nhập "%s" là: %s

                    Hãy đăng nhập và đổi sang mật khẩu của riêng bạn ngay.
                    Nếu bạn không yêu cầu đặt lại mật khẩu, hãy đổi mật khẩu sau khi đăng nhập.
                    """.formatted(fullName, username, password), StandardCharsets.UTF_8.name());
            Transport.send(message, smtp.user(), smtp.password());
        } catch (MessagingException | UnsupportedEncodingException exception) {
            throw new Unavailable("SMTP did not accept the password mail", exception);
        }
    }
}
