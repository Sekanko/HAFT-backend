package pl.neene.haft.users.records;

import java.time.Instant;

public record AccountDeletionResponse(
        String message,
        Instant deletionScheduledAt
) {
}
