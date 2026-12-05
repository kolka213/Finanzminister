package de.schwabe.finanzminister.contract;

import de.schwabe.finanzminister.user.CurrentUser;
import jakarta.validation.Valid;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.Response;

@Path("/contracts")
public class ContractResource {

    private final ContractService contractService;
    private final ContractDetectionService detectionService;
    private final CurrentUser currentUser;

    public ContractResource(final ContractService contractService, final ContractDetectionService detectionService,
            final CurrentUser currentUser) {
        this.contractService = contractService;
        this.detectionService = detectionService;
        this.currentUser = currentUser;
    }

    @GET
    public ContractOverview overview() {
        return this.contractService.overview();
    }

    @POST
    @Path("/detect")
    public ContractOverview detect() {
        this.detectionService.detect(this.currentUser.id());
        return this.contractService.overview();
    }

    @PATCH
    @Path("/{id}")
    public Response update(@PathParam("id") final long id, @Valid final UpdateContractRequest request) {
        return this.contractService.update(id, request)
                .map(contract -> Response.ok(contract).build())
                .orElseGet(() -> Response.status(Response.Status.NOT_FOUND).build());
    }
}
