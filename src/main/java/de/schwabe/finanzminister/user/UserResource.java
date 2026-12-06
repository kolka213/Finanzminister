package de.schwabe.finanzminister.user;

import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.MediaType;
import java.net.URI;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.RestResponse;

/**
 * User management, only for admins.
 */
@Path("/users")
@RolesAllowed(Role.ADMIN)
@Tag(name = "Users")
public class UserResource {

    private final UserService userService;

    public UserResource(final UserService userService) {
        this.userService = userService;
    }

    @GET
    public List<UserDto> listUsers() {
        return this.userService.listAll();
    }

    @POST
    @APIResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = UserDto.class)))
    public RestResponse<UserDto> createUser(@Valid final CreateUserRequest request) {
        final UserDto created = this.userService.create(request);
        return RestResponse.ResponseBuilder.<UserDto>created(URI.create("/api/users/" + created.id()))
                .entity(created)
                .build();
    }

    @PUT
    @Path("/{id}/password")
    public void setUserPassword(@PathParam("id") final long id, @Valid final SetPasswordRequest request) {
        this.userService.setPassword(id, request);
    }

    @DELETE
    @Path("/{id}")
    public void deleteUser(@PathParam("id") final long id) {
        this.userService.delete(id);
    }
}
