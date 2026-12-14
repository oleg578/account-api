package org.devcorner.accountapi.login.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequestDTO(@NotBlank String url) {
}
