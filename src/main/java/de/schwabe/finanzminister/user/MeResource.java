package de.schwabe.finanzminister.user;

import io.quarkus.security.Authenticated;
import jakarta.validation.Valid;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * The logged-in user.
 */
@Path("/me")
@Authenticated
@Tag(name = "Me")
public class MeResource {

    private final UserService userService;

    public MeResource(final UserService userService) {
        this.userService = userService;
    }

    @GET
    public UserDto getMe() {
        return this.userService.me();
    }

    @PUT
    @Path("/password")
    public void changeOwnPassword(@Valid final ChangePasswordRequest request) {
        this.userService.changeOwnPassword(request);
    }
}
