package de.schwabe.finanzminister.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank @Size(max = 60) @Pattern(regexp = "^[A-Za-z0-9._@-]+$",
                message = "may only contain letters, digits and . _ @ -") String username,
        @NotBlank @Size(min = UserService.MIN_PASSWORD_LENGTH, max = 72) String password,
        boolean admin) {
}
