package de.schwabe.finanzminister.common;

import jakarta.ws.rs.core.Response;
import java.util.Map;

/**
 * The request conflicts with existing data, sent as HTTP 409.
 */
public class ConflictException extends ApplicationException {

    public ConflictException(final ErrorCode code) {
        super(code, Map.of(), null);
    }

    @Override
    public Response.Status getStatus() {
        return Response.Status.CONFLICT;
    }
}
