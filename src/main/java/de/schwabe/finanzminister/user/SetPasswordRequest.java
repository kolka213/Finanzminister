package de.schwabe.finanzminister.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Password reset by an admin.
 */
public record SetPasswordRequest(@NotBlank @Size(min = UserService.MIN_PASSWORD_LENGTH, max = 72) String password) {
}
