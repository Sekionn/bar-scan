package com.juuls_trinkets.bar_scan.service.passwordreset;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.juuls_trinkets.bar_scan.dto.PasswordResetEmailEventDTO;
import com.juuls_trinkets.bar_scan.exception.BadRequestException;
import com.juuls_trinkets.bar_scan.model.AppUser;
import com.juuls_trinkets.bar_scan.model.PasswordResetToken;
import com.juuls_trinkets.bar_scan.repository.PasswordResetTokenRepository;
import com.juuls_trinkets.bar_scan.repository.UserRepository;

@Service
public class PasswordResetService implements PasswordResetApplicationService {

    private static final String ROLE_ADMIN = "ROLE_ADMIN";
    private static final Duration TOKEN_LIFETIME = Duration.ofHours(1);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetEmailPublisher emailPublisher;
    private final String frontendBaseUrl;

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            PasswordResetEmailPublisher emailPublisher,
            @Value("${app.frontend.base-url}") String frontendBaseUrl
    ) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailPublisher = emailPublisher;
        this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
    }

    @Transactional
    @Override
    public void requestCompanyAdminPasswordReset(String email) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        userRepository.findByUsername(normalizedEmail)
                .filter(user -> ROLE_ADMIN.equals(user.getRole()))
                .ifPresent(this::issuePasswordSetupEmail);
    }

    @Transactional
    @Override
    public void completePasswordReset(String token, String password) {
        Instant now = Instant.now();
        PasswordResetToken resetToken = tokenRepository.findUsableByHashForUpdate(hash(token), now)
                .orElseThrow(() -> new BadRequestException("This password link is invalid or has expired."));
        AppUser user = userRepository.findById(resetToken.userId())
                .filter(AppUser::isActive)
                .filter(candidate -> ROLE_ADMIN.equals(candidate.getRole()))
                .orElseThrow(() -> new BadRequestException("This password link is invalid or has expired."));

        userRepository.updatePassword(user.getId(), passwordEncoder.encode(password));
        tokenRepository.markUsed(resetToken.id(), now);
    }

    @Transactional
    @Override
    public void issuePasswordSetupEmail(AppUser user) {
        Instant now = Instant.now();
        String rawToken = generateToken();
        PasswordResetToken resetToken = new PasswordResetToken(
                UUID.randomUUID(),
                user.getId(),
                hash(rawToken),
                now.plus(TOKEN_LIFETIME)
        );

        tokenRepository.invalidateActiveTokens(user.getId(), now);
        tokenRepository.create(resetToken);
        emailPublisher.publishAfterCommit(new PasswordResetEmailEventDTO(
                user.getId(),
                user.getUsername(),
                frontendBaseUrl + "/set-password?token=" + rawToken
        ));
    }

    private static String generateToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }
}
