package pl.neene.haft.forum.records.member;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddGroupMemberRequest(
        @NotNull(message = "User id is required")
        UUID userId
) {
}
