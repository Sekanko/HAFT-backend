package pl.neene.haft.users.records;

import io.swagger.v3.oas.annotations.media.Schema;
import pl.neene.haft.common.enums.Visibility;

import java.time.Instant;
import java.util.UUID;

public record MyProfileResponse(
        UUID id,
        String email,
        String username,
        String firstName,
        String lastName,
        String avatarUrl,
        Visibility visibility,
        boolean showRealName,
        boolean emailVerified,
        @Schema(description = "When the account will be deleted, `null` if no deletion is scheduled")
        Instant deletionScheduledAt
) {
}
