package com.juuls_trinkets.bar_scan.events.passwordreset;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.juuls_trinkets.bar_scan.config.RabbitMqTopology;
import com.juuls_trinkets.bar_scan.dto.PasswordResetEmailEventDTO;
import com.juuls_trinkets.bar_scan.service.passwordreset.PasswordResetEmailService;

import jakarta.validation.Valid;

@Component
public class PasswordResetEmailMessageListener {

    private final PasswordResetEmailService passwordResetEmailService;

    public PasswordResetEmailMessageListener(PasswordResetEmailService passwordResetEmailService) {
        this.passwordResetEmailService = passwordResetEmailService;
    }

    @RabbitListener(queues = RabbitMqTopology.PASSWORD_RESET_QUEUE)
    public void handle(@Valid PasswordResetEmailEventDTO event) {
        passwordResetEmailService.sendPasswordSetupEmail(event);
    }
}
