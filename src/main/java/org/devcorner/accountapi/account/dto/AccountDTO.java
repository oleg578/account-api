package org.devcorner.accountapi.account.dto;

import jakarta.validation.constraints.NotBlank;

public record AccountDTO(Long id, @NotBlank String email, @NotBlank String name, @NotBlank String role) {
}
