package de.finanzminister.common;

/**
 * Fachlich ungültige Anfrage, wird als HTTP 400 mit Meldung ausgeliefert.
 */
public class BadRequestMessageException extends RuntimeException {

    public BadRequestMessageException(final String message) {
        super(message);
    }
}
