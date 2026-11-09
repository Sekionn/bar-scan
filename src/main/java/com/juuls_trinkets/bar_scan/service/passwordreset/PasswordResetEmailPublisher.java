package com.juuls_trinkets.bar_scan.service.passwordreset;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.juuls_trinkets.bar_scan.config.RabbitMqTopology;
import com.juuls_trinkets.bar_scan.dto.PasswordResetEmailEventDTO;

@Service
public class PasswordResetEmailPublisher {

    private static final Logger logger = LoggerFactory.getLogger(PasswordResetEmailPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public PasswordResetEmailPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishAfterCommit(PasswordResetEmailEventDTO event) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            publish(event);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                publish(event);
            }
        });
    }

    private void publish(PasswordResetEmailEventDTO event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMqTopology.PASSWORD_RESET_EXCHANGE,
                    RabbitMqTopology.PASSWORD_RESET_ROUTING_KEY,
                    event
            );
        } catch (RuntimeException ex) {
            logger.warn("Password setup email event could not be published for userId={}", event.userId(), ex);
        }
    }
}
