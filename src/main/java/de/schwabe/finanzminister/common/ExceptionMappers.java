package de.schwabe.finanzminister.common;

import jakarta.ws.rs.core.Response;
import java.time.format.DateTimeParseException;
import java.util.Map;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

public class ExceptionMappers {

    @ServerExceptionMapper
    public Response mapApplication(final ApplicationException exception) {
        return Response.status(exception.getStatus()).entity(exception.toDto()).build();
    }

    @ServerExceptionMapper
    public Response mapDateTimeParse(final DateTimeParseException exception) {
        final ErrorCode code = ErrorCode.INVALID_DATE;
        return Response.status(Response.Status.BAD_REQUEST)
                .entity(new ErrorDto(code.name(), code.getDefaultMessage(), Map.of()))
                .build();
    }
}
