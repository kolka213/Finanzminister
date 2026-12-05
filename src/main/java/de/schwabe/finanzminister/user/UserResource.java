package de.schwabe.finanzminister.user;

import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import java.util.List;

/**
 * User management, only for admins.
 */
@Path("/users")
@RolesAllowed(Role.ADMIN)
public class UserResource {

    private final UserService userService;

    public UserResource(final UserService userService) {
        this.userService = userService;
    }

    @GET
    public List<UserDto> list() {
        return this.userService.listAll();
    }

    @POST
    public Response create(@Valid final CreateUserRequest request) {
        final UserDto created = this.userService.create(request);
        return Response.created(URI.create("/api/users/" + created.id())).entity(created).build();
    }

    @PUT
    @Path("/{id}/password")
    public Response setPassword(@PathParam("id") final long id, @Valid final SetPasswordRequest request) {
        this.userService.setPassword(id, request);
        return Response.noContent().build();
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") final long id) {
        this.userService.delete(id);
        return Response.noContent().build();
    }
}
