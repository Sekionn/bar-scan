package com.juuls_trinkets.bar_scan.service.passwordreset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.juuls_trinkets.bar_scan.dto.PasswordResetEmailEventDTO;
import com.juuls_trinkets.bar_scan.exception.BadRequestException;
import com.juuls_trinkets.bar_scan.model.AppUser;
import com.juuls_trinkets.bar_scan.model.PasswordResetToken;
import com.juuls_trinkets.bar_scan.repository.PasswordResetTokenRepository;
import com.juuls_trinkets.bar_scan.repository.UserRepository;

class PasswordResetServiceTests {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordResetTokenRepository tokenRepository = mock(PasswordResetTokenRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final PasswordResetEmailPublisher emailPublisher = mock(PasswordResetEmailPublisher.class);
    private final PasswordResetService service = new PasswordResetService(
            userRepository,
            tokenRepository,
            passwordEncoder,
            emailPublisher,
            "https://bar-scan.example"
    );

    @Test
    void setupEmailStoresOnlyAHashedToken() {
        AppUser admin = adminUser();
        Instant beforeIssue = Instant.now();

        service.issuePasswordSetupEmail(admin);

        ArgumentCaptor<PasswordResetToken> tokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
        ArgumentCaptor<PasswordResetEmailEventDTO> eventCaptor = ArgumentCaptor.forClass(PasswordResetEmailEventDTO.class);
        verify(tokenRepository).invalidateActiveTokens(any(UUID.class), any(Instant.class));
        verify(tokenRepository).create(tokenCaptor.capture());
        verify(emailPublisher).publishAfterCommit(eventCaptor.capture());

        String rawToken = eventCaptor.getValue().passwordSetupUrl().substring(
                eventCaptor.getValue().passwordSetupUrl().indexOf("token=") + "token=".length()
        );
        assertThat(tokenCaptor.getValue().tokenHash()).hasSize(64).isNotEqualTo(rawToken);
        assertThat(tokenCaptor.getValue().expiresAt()).isAfter(beforeIssue.plusSeconds(59 * 60));
        assertThat(tokenCaptor.getValue().expiresAt()).isBefore(beforeIssue.plusSeconds(61 * 60));
    }

    @Test
    void completionChangesPasswordAndConsumesToken() {
        AppUser admin = adminUser();
        PasswordResetToken token = new PasswordResetToken(
                UUID.randomUUID(),
                admin.getId(),
                "a".repeat(64),
                Instant.now().plusSeconds(60)
        );
        when(tokenRepository.findUsableByHashForUpdate(any(String.class), any(Instant.class)))
                .thenReturn(Optional.of(token));
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(passwordEncoder.encode("new-password")).thenReturn("new-password-hash");

        service.completePasswordReset("valid-token", "new-password");

        verify(userRepository).updatePassword(admin.getId(), "new-password-hash");
        verify(tokenRepository).markUsed(any(UUID.class), any(Instant.class));
    }

    @Test
    void completionRejectsAnUnknownOrExpiredToken() {
        when(tokenRepository.findUsableByHashForUpdate(any(String.class), any(Instant.class)))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.completePasswordReset("invalid-token", "new-password"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("This password link is invalid or has expired.");

        verifyNoInteractions(userRepository, passwordEncoder, emailPublisher);
    }

    private AppUser adminUser() {
        return new AppUser(
                UUID.randomUUID(),
                "admin@example.com",
                "password-hash",
                UUID.randomUUID(),
                null,
                "ROLE_ADMIN"
        );
    }
}
