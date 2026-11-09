package com.juuls_trinkets.bar_scan.service.passwordreset;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import com.juuls_trinkets.bar_scan.dto.PasswordResetEmailEventDTO;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class PasswordResetEmailService {

    private static final Logger logger = LoggerFactory.getLogger(PasswordResetEmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String fromEmail;

    public PasswordResetEmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${app.signup.email.from:support.bar-scan@juuls-trinkets.com}") String fromEmail
    ) {
        this.mailSenderProvider = mailSenderProvider;
        this.fromEmail = fromEmail;
    }

    public void sendPasswordSetupEmail(PasswordResetEmailEventDTO event) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null || fromEmail.isBlank()) {
            logger.warn("Password setup email skipped because SMTP configuration is incomplete");
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(event.recipientEmail());
            helper.setSubject("Set your Bar'scan password");
            helper.setText(plainTextBody(event), htmlBody(event));
            mailSender.send(message);
        } catch (MessagingException | RuntimeException ex) {
            logger.warn("Password setup email could not be sent through SMTP", ex);
        }
    }

    private static String plainTextBody(PasswordResetEmailEventDTO event) {
        return """
                Your Bar'scan company admin account is ready.

                Use this link to set your password. It expires in one hour and can only be used once:
                %s
                """.formatted(event.passwordSetupUrl());
    }

    private static String htmlBody(PasswordResetEmailEventDTO event) {
        return """
                <h2>Your Bar&#39;scan company admin account is ready</h2>
                <p>Use the link below to set your password. It expires in one hour and can only be used once.</p>
                <p><a href="%s">Set your password</a></p>
                """.formatted(escapeHtmlAttribute(event.passwordSetupUrl()));
    }

    private static String escapeHtmlAttribute(String value) {
        return value
                .replace("&", "&amp;")
                .replace("\"", "&quot;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
