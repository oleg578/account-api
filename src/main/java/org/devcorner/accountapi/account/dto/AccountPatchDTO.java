package org.devcorner.accountapi.account.dto;

import jakarta.validation.constraints.Pattern;

/**
 * Partial update of an account (JSON Merge Patch semantics): a {@code null} or absent field is left unchanged.
 * Both columns are NOT NULL, so there is no "set to null" case to distinguish from "absent".
 * {@code @Pattern} accepts {@code null}, so it only rejects a present but blank value.
 */
public record AccountPatchDTO(
        @Pattern(regexp = ".*\\S.*", message = "must not be blank") String email,
        @Pattern(regexp = ".*\\S.*", message = "must not be blank") String name,
        @Pattern(regexp = ".*\\S.*", message = "must not be blank") String role) {
}
