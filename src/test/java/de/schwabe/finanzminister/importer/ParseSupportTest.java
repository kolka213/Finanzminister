package de.schwabe.finanzminister.importer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Amounts are the base of every total: each bank format has one fixed notation, nothing is guessed.
 */
class ParseSupportTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "1.234,56|1234.56",
            "-1.234,56|-1234.56",
            "1.234.567,89|1234567.89",
            "1234,5|1234.50",
            "-0,01|-0.01",
            "0,00|0.00",
            "1.234|1234.00",
            "' 12,30 '|12.30"})
    void parsesGermanAmounts(final String raw, final String expected) {
        assertEquals(new BigDecimal(expected), ParseSupport.germanAmount(raw));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "-45.520000|-45.52",
            "1234.565|1234.57",
            "1234.564|1234.56",
            "-0.005|-0.01",
            "100|100.00"})
    void parsesDotDecimalAmountsRoundedToCents(final String raw, final String expected) {
        assertEquals(new BigDecimal(expected), ParseSupport.decimal(raw));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "12,34,56", "1.234,56 EUR"})
    void rejectsInvalidAmounts(final String raw) {
        assertThrows(ImportException.class, () -> ParseSupport.germanAmount(raw));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "DE22 1000 0000 0000 0000 02|DE22100000000000000002",
            "de22100000000000000002|DE22100000000000000002",
            "DE22100000000000000002|DE22100000000000000002"})
    void normalizesCounterpartyIbans(final String raw, final String expected) {
        assertEquals(Optional.of(expected), ParseSupport.iban(raw));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "0000000000", "GA NR00001234 BLZ13050000 0"})
    void ignoresValuesThatAreNoIban(final String raw) {
        assertEquals(Optional.empty(), ParseSupport.iban(raw));
    }
}
