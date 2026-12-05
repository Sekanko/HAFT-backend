package pl.neene.haft.users.records;

import pl.neene.haft.common.enums.Visibility;

import java.util.UUID;

public record MyProfileResponse(
        UUID id,
        String email,
        String username,
        String firstName,
        String lastName,
        String avatarUrl,
        Visibility visibility,
        boolean showRealName
) {
}
