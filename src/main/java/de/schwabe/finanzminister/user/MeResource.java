package de.schwabe.finanzminister.user;

import io.quarkus.security.Authenticated;
import jakarta.validation.Valid;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;

/**
 * The logged-in user.
 */
@Path("/me")
@Authenticated
public class MeResource {

    private final UserService userService;

    public MeResource(final UserService userService) {
        this.userService = userService;
    }

    @GET
    public UserDto me() {
        return this.userService.me();
    }

    @PUT
    @Path("/password")
    public Response changePassword(@Valid final ChangePasswordRequest request) {
        this.userService.changeOwnPassword(request);
        return Response.noContent().build();
    }
}
