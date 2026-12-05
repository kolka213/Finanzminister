package de.schwabe.finanzminister.account;

import java.util.Locale;
import java.util.Optional;

public final class Iban {

    private Iban() {
    }

    public static Optional<String> normalize(final String raw) {
        return Optional.ofNullable(raw)
                .map(value -> value.replace(" ", "").toUpperCase(Locale.ROOT))
                .filter(value -> !value.isEmpty());
    }
}
