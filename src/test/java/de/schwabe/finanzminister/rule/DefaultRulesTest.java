package de.schwabe.finanzminister.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.schwabe.finanzminister.testsupport.SparkasseCsv;
import de.schwabe.finanzminister.testsupport.TestUser;
import io.quarkus.test.junit.QuarkusTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Default rules recognize the booking texts real bank exports use.
 */
@QuarkusTest
class DefaultRulesTest {

    private static final String GIRO = "DE11100000000000000001";
    private static final String EMPLOYER = "DE33100000000000000003";

    @Test
    void sparkasseSalaryBookingTextIsSalary() {
        final TestUser user = TestUser.create();
        final int giro = user.createAccount("Giro", GIRO);
        user.importCsv(giro, new SparkasseCsv(GIRO)
                .booked("2026-11-27", "2026-11-27", "LOHN  GEHALT", "Arbeitgeber Beispiel GmbH", EMPLOYER,
                        "3.100,00")
                .booked("2026-10-28", "2026-10-28", "LOHN GEHALT", "Arbeitgeber Beispiel GmbH", EMPLOYER,
                        "3.100,00"));

        assertEquals(List.of("SALARY", "SALARY"),
                user.bookings(Map.of("search", "Arbeitgeber")).getList("items.categoryCode"));
    }
}
