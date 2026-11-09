package com.juuls_trinkets.bar_scan.dto;

import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PasswordResetEmailEventDTO(
        @NotNull UUID userId,
        @Email @NotBlank String recipientEmail,
        @NotBlank String passwordSetupUrl
) {
}
