package de.finanzminister.common;

import de.finanzminister.importer.ImportException;
import jakarta.ws.rs.core.Response;
import java.time.format.DateTimeParseException;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

public class ExceptionMappers {

    @ServerExceptionMapper
    public Response mapConflict(final ConflictException exception) {
        return Response.status(Response.Status.CONFLICT).entity(new ErrorDto(exception.getMessage())).build();
    }

    @ServerExceptionMapper
    public Response mapBadRequest(final BadRequestMessageException exception) {
        return Response.status(Response.Status.BAD_REQUEST).entity(new ErrorDto(exception.getMessage())).build();
    }

    @ServerExceptionMapper
    public Response mapDateTimeParse(final DateTimeParseException exception) {
        return Response.status(Response.Status.BAD_REQUEST).entity(new ErrorDto("Ungültiges Datum")).build();
    }

    @ServerExceptionMapper
    public Response mapImport(final ImportException exception) {
        return Response.status(Response.Status.BAD_REQUEST).entity(new ErrorDto(exception.getMessage())).build();
    }
}
