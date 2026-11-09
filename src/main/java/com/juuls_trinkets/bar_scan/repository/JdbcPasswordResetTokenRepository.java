package com.juuls_trinkets.bar_scan.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import com.juuls_trinkets.bar_scan.model.PasswordResetToken;

@Repository
public class JdbcPasswordResetTokenRepository implements PasswordResetTokenRepository {

    private final NamedParameterJdbcTemplate template;

    public JdbcPasswordResetTokenRepository(NamedParameterJdbcTemplate template) {
        this.template = template;
    }

    @Override
    public void invalidateActiveTokens(UUID userId, Instant usedAt) {
        template.update(
                """
                update password_reset_tokens
                set used_at = :usedAt
                where user_id = :userId
                  and used_at is null
                """,
                Map.of(
                        "userId", userId.toString(),
                        "usedAt", Timestamp.from(usedAt)
                )
        );
    }

    @Override
    public void create(PasswordResetToken token) {
        template.update(
                """
                insert into password_reset_tokens(id, user_id, token_hash, expires_at)
                values(:id, :userId, :tokenHash, :expiresAt)
                """,
                new MapSqlParameterSource()
                        .addValue("id", token.id().toString())
                        .addValue("userId", token.userId().toString())
                        .addValue("tokenHash", token.tokenHash())
                        .addValue("expiresAt", Timestamp.from(token.expiresAt()))
        );
    }

    @Override
    public Optional<PasswordResetToken> findUsableByHashForUpdate(String tokenHash, Instant now) {
        List<PasswordResetToken> tokens = template.query(
                """
                select id, user_id, token_hash, expires_at
                from password_reset_tokens
                where token_hash = :tokenHash
                  and used_at is null
                  and expires_at > :now
                for update
                """,
                Map.of(
                        "tokenHash", tokenHash,
                        "now", Timestamp.from(now)
                ),
                (result, rowNumber) -> new PasswordResetToken(
                        UUID.fromString(result.getString("id")),
                        UUID.fromString(result.getString("user_id")),
                        result.getString("token_hash"),
                        result.getTimestamp("expires_at").toInstant()
                )
        );
        return tokens.stream().findFirst();
    }

    @Override
    public void markUsed(UUID tokenId, Instant usedAt) {
        template.update(
                """
                update password_reset_tokens
                set used_at = :usedAt
                where id = :id
                  and used_at is null
                """,
                Map.of(
                        "id", tokenId.toString(),
                        "usedAt", Timestamp.from(usedAt)
                )
        );
    }
}
