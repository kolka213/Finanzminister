package de.schwabe.finanzminister.user;

import java.time.OffsetDateTime;

public record UserDto(Long id, String username, boolean admin, OffsetDateTime createdAt) {

    public static UserDto from(final User user) {
        return new UserDto(user.getId(), user.getUsername(), user.isAdmin(), user.getCreatedAt());
    }
}
