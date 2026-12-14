package org.devcorner.accountapi.dto;

import org.springframework.data.domain.Page;

import java.util.List;

public record PageResponseDTO<T>(List<T> content, PageMetadata page) {

    public static <T> PageResponseDTO<T> from(Page<T> page) {
        return new PageResponseDTO<>(
                page.getContent(),
                new PageMetadata(page.getSize(), (long) page.getNumber() + 1,
                        page.getTotalElements(), page.getTotalPages())
        );
    }

    public record PageMetadata(int size, long number, long totalElements, int totalPages) {
    }
}
