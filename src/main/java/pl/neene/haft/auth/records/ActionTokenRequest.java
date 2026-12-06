package pl.neene.haft.auth.records;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ActionTokenRequest(
        @Schema(description = "Value of the `token` query parameter from the link in the email")
        @NotBlank(message = "Token cannot be blank")
        @Size(max = 100, message = "Token is too long")
        String token
) {
}
