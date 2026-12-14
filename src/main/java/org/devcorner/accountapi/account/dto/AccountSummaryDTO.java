package org.devcorner.accountapi.account.dto;

/**
 * Account without id (see {@link AccountDTO} for full account details)
 */
public record AccountSummaryDTO(String email, String name, String role) {
}
