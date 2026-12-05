package de.schwabe.finanzminister.common;

import jakarta.ws.rs.core.Response;
import java.util.Map;

/**
 * Base class for domain errors that are sent to the client as {@link ErrorDto}: an {@link ErrorCode}, its parameters
 * and the English message.
 */
public abstract class ApplicationException extends RuntimeException {

    private final ErrorCode code;
    private final Map<String, String> params;

    protected ApplicationException(final ErrorCode code, final Map<String, String> params, final Throwable cause) {
        super(format(code, params), cause);
        this.code = code;
        this.params = Map.copyOf(params);
    }

    public ErrorCode getCode() {
        return this.code;
    }

    public Map<String, String> getParams() {
        return this.params;
    }

    public abstract Response.Status getStatus();

    public ErrorDto toDto() {
        return new ErrorDto(this.code.name(), this.getMessage(), this.params);
    }

    private static String format(final ErrorCode code, final Map<String, String> params) {
        return params.entrySet().stream()
                .reduce(code.getDefaultMessage(),
                        (message, param) -> message.replace("{" + param.getKey() + "}", param.getValue()),
                        (left, right) -> right);
    }
}
