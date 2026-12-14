package org.devcorner.accountapi.login;

/**
 * Published to {@link org.devcorner.accountapi.config.KafkaTopicConfig#ACCOUNT_LOGIN_TOPIC} after a login is recorded.
 */
public record AccountLoginEvent(Long accountId, String url) {
}
