package de.finanzminister.common;

import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

public class ExceptionMappers {

    @ServerExceptionMapper
    public Response mapConflict(final ConflictException exception) {
        return Response.status(Response.Status.CONFLICT).entity(new ErrorDto(exception.getMessage())).build();
    }
}
