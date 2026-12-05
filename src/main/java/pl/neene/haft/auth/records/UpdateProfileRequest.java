package pl.neene.haft.auth.records;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import pl.neene.haft.common.enums.Visibility;

import java.util.UUID;

import static pl.neene.haft.common.utils.Strings.trimToNull;

public record UpdateProfileRequest(
        @NotBlank
        @Size(min = 5, max = 72, message = "Password must be between 5 and 72 characters long")
        String password,

        @Schema(description = "New password. Omit to keep the current one.")
        @Size(min = 5, max = 72, message = "New password must be between 5 and 72 characters long")
        String newPassword,

        @Email
        String email,

        @Size(min = 3, max = 40, message = "Username must be between 3 and 40 characters long")
        @Pattern(regexp = "^[A-Za-z0-9_.]+$", message = "Username can contain only letters, digits, '_' and '.'")
        String username,

        @Size(max = 255, message = "Surname cannot be longer than 255 characters")
        String firstName,

        @Size(max = 255, message = "Lastname cannot be longer than 255 characters")
        String lastName,
        Visibility visibility,
        Boolean showRealName,
        @Schema(description = "Id of an uploaded file with purpose `AVATAR`. Replaces the current avatar.")
        UUID avatarMediaId
) {
    public UpdateProfileRequest {
        email = trimToNull(email);
        username = trimToNull(username);
        firstName = trimToNull(firstName);
        lastName = trimToNull(lastName);
    }
}
