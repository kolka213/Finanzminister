package de.schwabe.finanzminister.user;

/**
 * Role names as stored in {@code app_user.role} and used in {@code @RolesAllowed}.
 */
public final class Role {

    public static final String ADMIN = "admin";
    public static final String USER = "user";

    private Role() {
    }
}
