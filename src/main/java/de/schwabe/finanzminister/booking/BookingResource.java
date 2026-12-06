package de.schwabe.finanzminister.booking;

import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import java.time.LocalDate;
import java.util.Optional;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/bookings")
@Tag(name = "Bookings")
public class BookingResource {

    private final BookingService bookingService;

    public BookingResource(final BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GET
    public BookingPage searchBookings(@QueryParam("accountId") final Long accountId,
            @QueryParam("categoryId") final Long categoryId,
            @QueryParam("contractId") final Long contractId,
            @QueryParam("uncategorized") @DefaultValue("false") final boolean uncategorized,
            @QueryParam("from") final LocalDate from,
            @QueryParam("to") final LocalDate to,
            @QueryParam("search") final String search,
            @QueryParam("page") @DefaultValue("0") final int page,
            @QueryParam("size") @DefaultValue("50") final int size) {
        final BookingFilter filter = new BookingFilter(Optional.ofNullable(accountId), Optional.ofNullable(categoryId),
                Optional.ofNullable(contractId),
                uncategorized, Optional.ofNullable(from), Optional.ofNullable(to), Optional.ofNullable(search));
        return this.bookingService.search(filter, page, size);
    }

    @PUT
    @Path("/{id}/category")
    public AssignCategoryResult assignBookingCategory(@PathParam("id") final long id,
            final AssignCategoryRequest request) {
        return this.bookingService.assignCategory(id, request);
    }
}
