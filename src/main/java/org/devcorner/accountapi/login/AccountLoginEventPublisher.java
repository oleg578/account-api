package org.devcorner.accountapi.login;

import lombok.extern.slf4j.Slf4j;
import org.devcorner.accountapi.config.KafkaTopicConfig;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sends login events to Kafka only after the login row is committed, so a rolled-back
 * insert never produces a message.
 */
@Slf4j
@Component
public class AccountLoginEventPublisher {

    private final KafkaTemplate<String, AccountLoginEvent> kafkaTemplate;

    public AccountLoginEventPublisher(KafkaTemplate<String, AccountLoginEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishAccountLogin(AccountLoginEvent event) {
        String key = event.accountId().toString();
        try {
            kafkaTemplate.send(KafkaTopicConfig.ACCOUNT_LOGIN_TOPIC, key, event)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to send login event for account {} to topic {}",
                                    event.accountId(), KafkaTopicConfig.ACCOUNT_LOGIN_TOPIC, ex);
                        }
                    });
        } catch (RuntimeException ex) {
            // send() throws synchronously when broker metadata is unavailable within max.block.ms
            log.error("Failed to send login event for account {} to topic {}",
                    event.accountId(), KafkaTopicConfig.ACCOUNT_LOGIN_TOPIC, ex);
        }
    }
}
