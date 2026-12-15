package org.devcorner.accountapi.login;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.devcorner.accountapi.config.KafkaTopicConfig;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountLoginKafkaProducer {
    private final KafkaTemplate<String, String> kafkaTemplate;

    public void send(String key, String msg) {
        kafkaTemplate.send(KafkaTopicConfig.ACCOUNT_LOGIN_TOPIC, key, msg)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to send message with key {}", key, ex);
                    } else {
                        log.info("Sent to partition {} offset {}",
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }
}
