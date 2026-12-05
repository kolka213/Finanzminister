package de.schwabe.finanzminister.savings;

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

@Path("/savings-goals")
public class SavingsGoalResource {

    private final SavingsGoalService savingsGoalService;

    public SavingsGoalResource(final SavingsGoalService savingsGoalService) {
        this.savingsGoalService = savingsGoalService;
    }

    @GET
    public List<SavingsGoalDto> list() {
        return this.savingsGoalService.list();
    }

    @POST
    public Response create(@Valid final SaveSavingsGoalRequest request) {
        final SavingsGoalDto created = this.savingsGoalService.create(request);
        return Response.created(URI.create("/api/savings-goals/" + created.id())).entity(created).build();
    }

    @PUT
    @Path("/{id}")
    public SavingsGoalDto update(@PathParam("id") final long id, @Valid final SaveSavingsGoalRequest request) {
        return this.savingsGoalService.update(id, request);
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") final long id) {
        this.savingsGoalService.delete(id);
        return Response.noContent().build();
    }
}
