package de.schwabe.finanzminister.account;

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

@Path("/accounts")
@Tag(name = "Accounts")
public class AccountResource {

    private final AccountService accountService;

    public AccountResource(final AccountService accountService) {
        this.accountService = accountService;
    }

    @GET
    public List<AccountDto> listAccounts() {
        return this.accountService.listAll();
    }

    @GET
    @Path("/{id}")
    public RestResponse<AccountDto> getAccount(@PathParam("id") final long id) {
        return this.accountService.findById(id)
                .map(RestResponse::ok)
                .orElseGet(RestResponse::notFound);
    }

    @POST
    @APIResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = AccountDto.class)))
    public RestResponse<AccountDto> createAccount(@Valid final CreateAccountRequest request) {
        final AccountDto created = this.accountService.create(request);
        return RestResponse.ResponseBuilder.<AccountDto>created(URI.create("/api/accounts/" + created.id()))
                .entity(created)
                .build();
    }

    @PUT
    @Path("/{id}/balance")
    public RestResponse<AccountDto> updateAccountBalance(@PathParam("id") final long id,
            @Valid final UpdateBalanceRequest request) {
        return this.accountService.updateBalance(id, request)
                .map(RestResponse::ok)
                .orElseGet(RestResponse::notFound);
    }

    @PUT
    @Path("/{id}/net-worth-exclusion")
    public RestResponse<AccountDto> updateAccountNetWorthExclusion(@PathParam("id") final long id,
            @Valid final UpdateNetWorthExclusionRequest request) {
        return this.accountService.updateNetWorthExclusion(id, request)
                .map(RestResponse::ok)
                .orElseGet(RestResponse::notFound);
    }

    @DELETE
    @Path("/{id}")
    public RestResponse<Void> deleteAccount(@PathParam("id") final long id) {
        return this.accountService.delete(id) ? RestResponse.noContent() : RestResponse.notFound();
    }
}
