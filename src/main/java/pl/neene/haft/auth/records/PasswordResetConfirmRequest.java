package pl.neene.haft.auth.records;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordResetConfirmRequest(
        @Schema(description = "Value of the `token` query parameter from the link in the email")
        @NotBlank(message = "Token cannot be blank")
        @Size(max = 100, message = "Token is too long")
        String token,

        @NotBlank(message = "Password cannot be blank")
        @Size(min = 5, max = 72, message = "Password must be between 5 and 72 characters long")
        String newPassword
) {
}
