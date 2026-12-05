package pl.neene.haft.auth.records;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import static pl.neene.haft.common.utils.Strings.trimToNull;

public record RegisterUserRequest(
        @NotBlank(message = "Email cannot be blank")
        @Email(message = "Email is not valid")
        @Size(max = 255, message = "Email cannot be longer than 255 characters")
        String email,

        @NotBlank(message = "Username cannot be blank")
        @Size(min = 3, max = 40, message = "Username must be between 3 and 40 characters long")
        @Pattern(regexp = "^[A-Za-z0-9_.]+$", message = "Username can contain only letters, digits, '_' and '.'")
        String username,

        @NotBlank(message = "Password cannot be blank")
        @Size(min = 5, max = 72, message = "Password must be between 5 and 72 characters long")
        String password,

        @NotBlank(message = "Name cannot be blank")
        @Size(max = 255, message = "Name cannot be longer than 255 characters")
        String firstName,

        @NotBlank(message = "Surname cannot be blank")
        @Size(max = 255, message = "Surname cannot be longer than 255 characters")
        String  lastName
) {
    public RegisterUserRequest {
        email = trimToNull(email);
        username = trimToNull(username);
        firstName = trimToNull(firstName);
        lastName = trimToNull(lastName);
    }
}
