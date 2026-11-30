package de.finanzminister.rule;

import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Response;
import java.util.List;

@Path("/rules")
public class RuleResource {

    private final RuleService ruleService;
    private final CategorizationService categorizationService;

    public RuleResource(final RuleService ruleService, final CategorizationService categorizationService) {
        this.ruleService = ruleService;
        this.categorizationService = categorizationService;
    }

    @GET
    public List<RuleDto> list() {
        return this.ruleService.listAll();
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") final long id) {
        if (!this.ruleService.delete(id)) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        this.categorizationService.recategorizeAll();
        return Response.noContent().build();
    }
}
