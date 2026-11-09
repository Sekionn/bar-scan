package com.juuls_trinkets.bar_scan.dto;

import java.time.Instant;
import java.util.UUID;

public record PendingSignupRequestDTO(
        UUID id,
        String companyName,
        int allowedUserCount,
        String adminEmail,
        String message,
        Instant requestedAt
) {
}
