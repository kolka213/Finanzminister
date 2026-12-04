package de.schwabe.finanzminister.rule;

import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Response;
import java.util.List;

@Path("/rules")
public class RuleResource {

    private final RuleService ruleService;

    public RuleResource(final RuleService ruleService) {
        this.ruleService = ruleService;
    }

    @GET
    public List<RuleDto> list() {
        return this.ruleService.listAll();
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") final long id) {
        this.ruleService.delete(id);
        return Response.noContent().build();
    }
}
