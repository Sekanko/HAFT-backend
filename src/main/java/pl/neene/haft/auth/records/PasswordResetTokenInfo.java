package pl.neene.haft.auth.records;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

public record PasswordResetTokenInfo(
        @Schema(description = "Masked email of the account, e.g. `a***@example.com`")
        String email,
        Instant expiresAt
) {
}
