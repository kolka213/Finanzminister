package de.schwabe.finanzminister.forecast;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

@QuarkusTest
@TestSecurity(user = "admin", roles = "admin")
class ForecastResourceTest {

    @Test
    void forecastsFromTheCurrentBalance() {
        final int account = given().contentType(ContentType.JSON)
                .body(Map.of("name", "Giro Prognosetest", "bankFormat", "SPARKASSE_CSV_CAMT_V2"))
                .when().post("/api/accounts")
                .then().statusCode(201).extract().path("id");
        given().multiPart("file", "prognose.csv", this.statement())
                .when().post("/api/accounts/" + account + "/import")
                .then().statusCode(200);
        given().contentType(ContentType.JSON)
                .body(Map.of("balance", 2000, "balanceDate", LocalDate.now().toString()))
                .when().put("/api/accounts/" + account + "/balance")
                .then().statusCode(200);

        final LocalDate today = LocalDate.now();
        final LocalDate until = YearMonth.from(today).plusMonths(1).atEndOfMonth();
        given().queryParam("months", 2)
                .when().get("/api/forecast")
                .then().statusCode(200)
                .body("available", equalTo(true))
                .body("today", equalTo(today.toString()))
                .body("until", equalTo(until.toString()))
                .body("points.size()", equalTo((int) ChronoUnit.DAYS.between(today, until) + 1))
                .body("points[0].date", equalTo(today.toString()))
                .body("monthEnds.size()", equalTo(2))
                .body("incomeMonthly", greaterThanOrEqualTo(2500f))
                .body("fixedCostsMonthly", greaterThanOrEqualTo(900f))
                .body("entries.findAll { it.name == 'Arbeitgeber Prognose GmbH' }.kind", everyItem(equalTo("INCOME")))
                .body("entries.findAll { it.name == 'Arbeitgeber Prognose GmbH' }.amount", hasItem(2500f))
                .body("entries.findAll { it.name == 'Wohnbau Prognose eG' }.amount", hasItem(-900f));
    }

    @Test
    void limitsTheForecastToTwelveMonths() {
        final LocalDate until = YearMonth.now().plusMonths(ForecastResource.MAX_MONTHS - 1L).atEndOfMonth();
        given().queryParam("months", 50)
                .when().get("/api/forecast")
                .then().statusCode(200)
                .body("until", equalTo(until.toString()));
    }

    /**
     * Sparkasse export with a monthly salary and rent in the last three months, relative to today.
     */
    private byte[] statement() {
        final String header = "\"Auftragskonto\";\"Buchungstag\";\"Valutadatum\";\"Buchungstext\";"
                + "\"Verwendungszweck\";\"Glaeubiger ID\";\"Mandatsreferenz\";\"Kundenreferenz (End-to-End)\";"
                + "\"Sammlerreferenz\";\"Lastschrift Ursprungsbetrag\";\"Auslagenersatz Ruecklastschrift\";"
                + "\"Beguenstigter/Zahlungspflichtiger\";\"Kontonummer/IBAN\";\"BIC (SWIFT-Code)\";\"Betrag\";"
                + "\"Waehrung\";\"Info\"";
        final LocalDate today = LocalDate.now();
        final String rows = IntStream.rangeClosed(1, 3)
                .mapToObj(month -> today.minusMonths(month))
                .flatMap(date -> Stream.of(
                        this.row(date, "GUTSCHRIFT", "Lohn " + date, "", "", "Arbeitgeber Prognose GmbH",
                                "DE65100100100000424242", "2500,00"),
                        this.row(date, "FOLGELASTSCHRIFT", "Miete " + date, "DE98ZZZ09999999999", "MIETE-1",
                                "Wohnbau Prognose eG", "DE48100100100000737373", "-900,00")))
                .collect(Collectors.joining("\r\n"));
        return (header + "\r\n" + rows + "\r\n").getBytes(StandardCharsets.UTF_8);
    }

    private String row(final LocalDate date, final String text, final String purpose, final String creditorId,
            final String mandate, final String counterparty, final String iban, final String amount) {
        final String day = date.format(DateTimeFormatter.ofPattern("dd.MM.yy"));
        return Stream.of("DE88100900001234567890", day, day, text, purpose, creditorId, mandate, "", "", "", "",
                        counterparty, iban, "", amount, "EUR", "Umsatz gebucht")
                .map(value -> "\"" + value + "\"")
                .collect(Collectors.joining(";"));
    }
}
