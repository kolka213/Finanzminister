package de.schwabe.finanzminister.common;

import jakarta.ws.rs.core.Response;
import java.util.Map;

/**
 * A referenced resource does not exist, sent as HTTP 404.
 */
public class ResourceNotFoundException extends ApplicationException {

    public ResourceNotFoundException(final ErrorCode code) {
        super(code, Map.of(), null);
    }

    public ResourceNotFoundException(final ErrorCode code, final Map<String, String> params) {
        super(code, params, null);
    }

    @Override
    public Response.Status getStatus() {
        return Response.Status.NOT_FOUND;
    }
}
