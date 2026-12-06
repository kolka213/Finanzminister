package de.schwabe.finanzminister.rule;

import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/rules")
@Tag(name = "Rules")
public class RuleResource {

    private final RuleService ruleService;

    public RuleResource(final RuleService ruleService) {
        this.ruleService = ruleService;
    }

    @GET
    public List<RuleDto> listRules() {
        return this.ruleService.listAll();
    }

    @DELETE
    @Path("/{id}")
    public void deleteRule(@PathParam("id") final long id) {
        this.ruleService.delete(id);
    }
}
