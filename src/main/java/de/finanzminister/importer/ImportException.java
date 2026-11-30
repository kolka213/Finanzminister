package de.finanzminister.importer;

public class ImportException extends RuntimeException {

    public ImportException(final String message) {
        super(message);
    }

    public ImportException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
