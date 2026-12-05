package de.schwabe.finanzminister.account;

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

@Path("/accounts")
public class AccountResource {

    private final AccountService accountService;

    public AccountResource(final AccountService accountService) {
        this.accountService = accountService;
    }

    @GET
    public List<AccountDto> list() {
        return this.accountService.listAll();
    }

    @GET
    @Path("/{id}")
    public Response get(@PathParam("id") final long id) {
        return this.accountService.findById(id)
                .map(account -> Response.ok(account).build())
                .orElseGet(() -> Response.status(Response.Status.NOT_FOUND).build());
    }

    @POST
    public Response create(@Valid final CreateAccountRequest request) {
        final AccountDto created = this.accountService.create(request);
        return Response.created(URI.create("/api/accounts/" + created.id())).entity(created).build();
    }

    @PUT
    @Path("/{id}/balance")
    public Response updateBalance(@PathParam("id") final long id, @Valid final UpdateBalanceRequest request) {
        return this.accountService.updateBalance(id, request)
                .map(account -> Response.ok(account).build())
                .orElseGet(() -> Response.status(Response.Status.NOT_FOUND).build());
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") final long id) {
        return this.accountService.delete(id)
                ? Response.noContent().build()
                : Response.status(Response.Status.NOT_FOUND).build();
    }
}
