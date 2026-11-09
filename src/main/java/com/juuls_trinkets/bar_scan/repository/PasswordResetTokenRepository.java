package com.juuls_trinkets.bar_scan.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import com.juuls_trinkets.bar_scan.model.PasswordResetToken;

public interface PasswordResetTokenRepository {

    void invalidateActiveTokens(UUID userId, Instant usedAt);

    void create(PasswordResetToken token);

    Optional<PasswordResetToken> findUsableByHashForUpdate(String tokenHash, Instant now);

    void markUsed(UUID tokenId, Instant usedAt);
}
