package de.schwabe.finanzminister.importer;

import de.schwabe.finanzminister.common.ApplicationException;
import de.schwabe.finanzminister.common.ErrorCode;
import jakarta.ws.rs.core.Response;
import java.util.Map;

/**
 * The uploaded file cannot be imported, sent as HTTP 400.
 */
public class ImportException extends ApplicationException {

    public ImportException(final ErrorCode code) {
        this(code, Map.of(), null);
    }

    public ImportException(final ErrorCode code, final Map<String, String> params) {
        this(code, params, null);
    }

    public ImportException(final ErrorCode code, final Map<String, String> params, final Throwable cause) {
        super(code, params, cause);
    }

    @Override
    public Response.Status getStatus() {
        return Response.Status.BAD_REQUEST;
    }
}
