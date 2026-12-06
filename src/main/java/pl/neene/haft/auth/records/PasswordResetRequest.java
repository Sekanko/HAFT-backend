package pl.neene.haft.auth.records;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import static pl.neene.haft.common.utils.Strings.trimToNull;

public record PasswordResetRequest(
        @NotBlank(message = "Email cannot be blank")
        @Email(message = "Email is not valid")
        String email
) {
    public PasswordResetRequest {
        email = trimToNull(email);
    }
}
