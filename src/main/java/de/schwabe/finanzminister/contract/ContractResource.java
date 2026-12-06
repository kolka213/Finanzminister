package de.schwabe.finanzminister.contract;

import de.schwabe.finanzminister.user.CurrentUser;
import jakarta.validation.Valid;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.RestResponse;

@Path("/contracts")
@Tag(name = "Contracts")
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
    public ContractOverview getContractOverview() {
        return this.contractService.overview();
    }

    @POST
    @Path("/detect")
    public ContractOverview detectContracts() {
        this.detectionService.detect(this.currentUser.id());
        return this.contractService.overview();
    }

    @PATCH
    @Path("/{id}")
    public RestResponse<ContractDto> updateContract(@PathParam("id") final long id,
            @Valid final UpdateContractRequest request) {
        return this.contractService.update(id, request)
                .map(RestResponse::ok)
                .orElseGet(RestResponse::notFound);
    }
}
