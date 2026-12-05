package de.schwabe.finanzminister.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Password change by the user themselves; requires the current password.
 */
public record ChangePasswordRequest(
        @NotBlank String currentPassword,
        @NotBlank @Size(min = UserService.MIN_PASSWORD_LENGTH, max = 72) String newPassword) {
}
