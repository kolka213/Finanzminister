package de.schwabe.finanzminister.savings;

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

@Path("/savings-goals")
@Tag(name = "Savings Goals")
public class SavingsGoalResource {

    private final SavingsGoalService savingsGoalService;

    public SavingsGoalResource(final SavingsGoalService savingsGoalService) {
        this.savingsGoalService = savingsGoalService;
    }

    @GET
    public List<SavingsGoalDto> listSavingsGoals() {
        return this.savingsGoalService.list();
    }

    @POST
    @APIResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = SavingsGoalDto.class)))
    public RestResponse<SavingsGoalDto> createSavingsGoal(@Valid final SaveSavingsGoalRequest request) {
        final SavingsGoalDto created = this.savingsGoalService.create(request);
        return RestResponse.ResponseBuilder.<SavingsGoalDto>created(URI.create("/api/savings-goals/" + created.id()))
                .entity(created)
                .build();
    }

    @PUT
    @Path("/{id}")
    public SavingsGoalDto updateSavingsGoal(@PathParam("id") final long id,
            @Valid final SaveSavingsGoalRequest request) {
        return this.savingsGoalService.update(id, request);
    }

    @DELETE
    @Path("/{id}")
    public void deleteSavingsGoal(@PathParam("id") final long id) {
        this.savingsGoalService.delete(id);
    }
}
