package de.schwabe.finanzminister.common;

import jakarta.ws.rs.core.Response;
import java.util.Map;

/**
 * Invalid request from a business point of view, sent as HTTP 400.
 */
public class BadRequestMessageException extends ApplicationException {

    public BadRequestMessageException(final ErrorCode code) {
        super(code, Map.of(), null);
    }

    @Override
    public Response.Status getStatus() {
        return Response.Status.BAD_REQUEST;
    }
}
