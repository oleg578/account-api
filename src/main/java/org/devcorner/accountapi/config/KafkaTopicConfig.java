package org.devcorner.accountapi.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;

@Configuration
public class KafkaTopicConfig {
    public static final String ACCOUNT_LOGIN_TOPIC = "account-login";
    public static final String ACCOUNT_TOPIC = "account";

    @Bean
    public KafkaAdmin.NewTopics accountTopics() {
        return new KafkaAdmin.NewTopics(
                shortLivedTopic(ACCOUNT_LOGIN_TOPIC),
                shortLivedTopic(ACCOUNT_TOPIC));
    }

    private static NewTopic shortLivedTopic(String name) {
        return TopicBuilder.name(name)
                .partitions(1)
                .replicas(1)
                .config(TopicConfig.RETENTION_MS_CONFIG, "3600000")  // 1 hour retention
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_DELETE)
                .build();
    }
}
