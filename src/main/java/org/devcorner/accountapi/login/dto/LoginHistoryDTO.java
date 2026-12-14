package org.devcorner.accountapi.login.dto;

import java.time.Instant;

public record LoginHistoryDTO(Long id, String url, Instant loggedAt) {
}
