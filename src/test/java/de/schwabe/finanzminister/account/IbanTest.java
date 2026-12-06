package de.schwabe.finanzminister.account;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.schwabe.finanzminister.importer.ParseSupport;
import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Transfers between own accounts are found by comparing IBANs, so the account IBAN as typed in the UI and the
 * counterparty IBAN from an import must end up in the same spelling.
 */
class IbanTest {

    private static final String NORMALIZED = "DE22100000000000000002";

    @ParameterizedTest
    @ValueSource(strings = {"DE22 1000 0000 0000 0000 02", "de22 1000 0000 0000 0000 02", "DE22100000000000000002"})
    void accountIbanMatchesImportedIbanWhateverTheSpelling(final String typed) {
        assertEquals(Optional.of(NORMALIZED), Iban.normalize(typed));
        assertEquals(Iban.normalize(typed), ParseSupport.iban(typed));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " "})
    void blankIbanIsEmpty(final String typed) {
        assertEquals(Optional.empty(), Iban.normalize(typed));
    }
}
