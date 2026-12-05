package de.schwabe.finanzminister.common;

import java.util.Map;

/**
 * Error body for all handled errors.
 *
 * @param code    stable {@link ErrorCode} name, used by the UI to show a translated text
 * @param message English message
 * @param params  values for the placeholders in the message
 */
public record ErrorDto(String code, String message, Map<String, String> params) {
}
