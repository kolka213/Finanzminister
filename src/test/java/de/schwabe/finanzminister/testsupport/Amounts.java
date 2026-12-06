package de.schwabe.finanzminister.testsupport;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.restassured.path.json.JsonPath;
import java.math.BigDecimal;

/**
 * Compares amounts exactly, as decimals, independent of their scale in the JSON.
 */
public final class Amounts {

    private Amounts() {
    }

    public static void assertAmount(final String expected, final JsonPath json, final String path) {
        assertEquals(0, new BigDecimal(expected).compareTo(new BigDecimal(json.getString(path))),
                () -> path + ": expected " + expected + " but was " + json.getString(path));
    }
}
