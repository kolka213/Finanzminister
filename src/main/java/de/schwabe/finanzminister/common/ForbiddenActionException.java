package de.schwabe.finanzminister.common;

import jakarta.ws.rs.core.Response;
import java.util.Map;

/**
 * The current user may not perform the action, sent as HTTP 403.
 */
public class ForbiddenActionException extends ApplicationException {

    public ForbiddenActionException(final ErrorCode code) {
        super(code, Map.of(), null);
    }

    @Override
    public Response.Status getStatus() {
        return Response.Status.FORBIDDEN;
    }
}
