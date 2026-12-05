package pl.neene.haft.auth.records;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import pl.neene.haft.common.enums.Visibility;

public record UpdateProfileRequest(
        @NotBlank
        @Size(min = 5, max = 72, message = "Password must be between 5 and 72 characters long")
        String password,

        @Email
        String email,

        @Size(max = 255, message = "Surname cannot be longer than 255 characters")
        String firstName,

        @Size(max = 255, message = "Lastname cannot be longer than 255 characters")
        String lastName,
        Visibility visibility
) {
}
