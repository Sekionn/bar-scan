package com.juuls_trinkets.bar_scan.dto;

import java.util.List;

public record PendingSignupRequestPageDTO(
        List<PendingSignupRequestDTO> requests,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
