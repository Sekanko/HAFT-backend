package pl.neene.haft.users.records;

import jakarta.validation.constraints.NotBlank;

public record AccountDeletionRequest(
        @NotBlank(message = "Password cannot be blank")
        String password
) {
}
