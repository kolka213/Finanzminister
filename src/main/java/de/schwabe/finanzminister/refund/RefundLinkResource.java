package de.schwabe.finanzminister.refund;

import jakarta.validation.Valid;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.MediaType;
import java.net.URI;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.RestResponse;

@Path("/refund-links")
@Tag(name = "Refund Links")
public class RefundLinkResource {

    private final RefundService refundService;

    public RefundLinkResource(final RefundService refundService) {
        this.refundService = refundService;
    }

    @GET
    @Path("/{id}")
    public RefundLinkDto getRefundLink(@PathParam("id") final long id) {
        return this.refundService.get(id);
    }

    /**
     * Bookings that can be linked with the given booking, with a suggested exact match.
     */
    @GET
    @Path("/candidates/{bookingId}")
    public RefundCandidates refundCandidates(@PathParam("bookingId") final long bookingId) {
        return this.refundService.candidates(bookingId);
    }

    @POST
    @APIResponse(responseCode = "201", description = "Created",
            content = @Content(mediaType = MediaType.APPLICATION_JSON,
                    schema = @Schema(implementation = RefundLinkDto.class)))
    public RestResponse<RefundLinkDto> createRefundLink(@Valid final SaveRefundLinkRequest request) {
        final RefundLinkDto created = this.refundService.create(request);
        return RestResponse.ResponseBuilder.<RefundLinkDto>created(URI.create("/api/refund-links/" + created.id()))
                .entity(created)
                .build();
    }

    @PUT
    @Path("/{id}")
    public RefundLinkDto updateRefundLink(@PathParam("id") final long id,
            @Valid final SaveRefundLinkRequest request) {
        return this.refundService.update(id, request);
    }

    @DELETE
    @Path("/{id}")
    public void deleteRefundLink(@PathParam("id") final long id) {
        this.refundService.delete(id);
    }
}
