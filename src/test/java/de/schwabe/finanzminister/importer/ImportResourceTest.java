package de.schwabe.finanzminister.importer;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import java.io.File;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

@QuarkusTest
@TestSecurity(user = "admin", roles = "admin")
class ImportResourceTest {

    @Test
    void importsSparkasseFileIdempotentlyAndReplacesPendingBookings() {
        final int depot = this.createAccount("Depot TR", "DE91100000000123456789", "TRADE_REPUBLIC_CSV");
        final int giro = this.createAccount("Giro Ospa", "DE27100777770209299700", "SPARKASSE_CSV_CAMT_V2");

        this.importFile(giro, "sparkasse-camt-v2.csv")
                .body("total", equalTo(8))
                .body("imported", equalTo(8))
                .body("duplicates", equalTo(0));

        this.importFile(giro, "sparkasse-camt-v2.csv")
                .body("imported", equalTo(1))
                .body("duplicates", equalTo(7))
                .body("pendingReplaced", equalTo(1));

        this.importFile(giro, "sparkasse-camt-v2-update.csv")
                .body("total", equalTo(3))
                .body("imported", equalTo(2))
                .body("duplicates", equalTo(1))
                .body("pendingReplaced", equalTo(1));

        final JsonPath page = given().queryParam("accountId", giro).queryParam("size", 100)
                .when().get("/api/bookings")
                .then().statusCode(200).extract().jsonPath();
        assertEquals(9, page.getInt("totalCount"));
        assertEquals(0, page.getList("items.findAll { it.status == 'PENDING' }").size());

        final Map<String, String> categoryByPurposeStart = page.<Map<String, Object>>getList("items").stream()
                .filter(item -> item.get("categoryName") != null)
                .collect(Collectors.toMap(item -> String.valueOf(item.get("bookingText")) + "|" + item.get("purpose"),
                        item -> String.valueOf(item.get("categoryName")), (first, second) -> first));
        assertEquals("Wohnen & Kredit", this.categoryOf(categoryByPurposeStart, "EINZUG RATE/ANNUITAET"));
        assertEquals("Bankgebühren", this.categoryOf(categoryByPurposeStart, "ENTGELTABSCHLUSS"));
        assertEquals("Bargeld", this.categoryOf(categoryByPurposeStart, "BARGELDAUSZAHLUNG"));
        assertEquals("Abos & Streaming", this.categoryOf(categoryByPurposeStart, "FOLGELASTSCHRIFT|D01"));
        assertEquals("Umbuchung & Sparen", this.categoryOf(categoryByPurposeStart, "ONLINE-UEBERWEISUNG|Depot"));

        this.importFile(depot, "trade-republic.csv")
                .body("imported", equalTo(8));
        final List<String> depotCategories = given().queryParam("accountId", depot)
                .when().get("/api/bookings")
                .then().statusCode(200).extract().jsonPath().getList("items.categoryName", String.class);
        assertEquals(List.of("Mobilität", "Lebensmittel", "Wertpapiere & Sparpläne", "Wertpapiere & Sparpläne",
                "null", "Wertpapiere & Sparpläne", "Umbuchung & Sparen", "Zinsen & Dividenden"),
                depotCategories.stream().map(String::valueOf).toList());
    }

    @Test
    void importsVrBankFileIdempotentlyAndCategorizesBookingTypes() {
        final int giro = this.createAccount("Giro VR", "DE38120300004711000001", "VR_BANK_CSV");

        this.importFile(giro, "vr-bank.csv")
                .body("total", equalTo(7))
                .body("imported", equalTo(7))
                .body("duplicates", equalTo(0));

        this.importFile(giro, "vr-bank.csv")
                .body("imported", equalTo(0))
                .body("duplicates", equalTo(7));

        final List<Map<String, Object>> items = given().queryParam("accountId", giro).queryParam("size", 100)
                .when().get("/api/bookings")
                .then().statusCode(200).extract().jsonPath().getList("items");
        final Map<String, String> categoryByBookingText = items.stream()
                .collect(Collectors.toMap(item -> String.valueOf(item.get("bookingText")) + "|" + item.get("purpose"),
                        item -> String.valueOf(item.get("categoryName")), (first, second) -> first));
        assertEquals("Bargeld", this.categoryOf(categoryByBookingText, "Auszahlung girocard"));
        assertEquals("Gehalt & Einkommen", this.categoryOf(categoryByBookingText, "Lohn/Gehalt/Rente"));
        assertEquals("Bankgebühren", this.categoryOf(categoryByBookingText, "Abschluss"));
        assertEquals("Versicherungen", this.categoryOf(categoryByBookingText, "Basislastschrift|Beitrag"));
        assertEquals("Energie & Nebenkosten", this.categoryOf(categoryByBookingText, "Basislastschrift|Abschlag"));
    }

    @Test
    void importsSparkasseCreditCardFileIdempotentlyAndCategorizesIt() {
        final int card = this.createAccount("Kreditkarte", null, "SPARKASSE_CREDIT_CARD_CSV");

        this.importFile(card, "sparkasse-credit-card.csv")
                .body("total", equalTo(6))
                .body("imported", equalTo(6))
                .body("duplicates", equalTo(0));

        this.importFile(card, "sparkasse-credit-card.csv")
                .body("imported", equalTo(0))
                .body("duplicates", equalTo(6));

        final List<Map<String, Object>> items = given().queryParam("accountId", card).queryParam("size", 100)
                .when().get("/api/bookings")
                .then().statusCode(200).extract().jsonPath().getList("items");
        final Map<String, String> categoryByText = items.stream()
                .collect(Collectors.toMap(item -> item.get("bookingText") + "|" + item.get("counterpartyName"),
                        item -> String.valueOf(item.get("categoryName")), (first, second) -> first));
        assertEquals("Umbuchung & Sparen", this.categoryOf(categoryByText, "Einzug des Rechnungsbetrages"));
        assertEquals("Bankgebühren", this.categoryOf(categoryByText, "KARTENPREIS"));
        assertEquals("Software & Internet", this.categoryOf(categoryByText, "Kartenumsatz|MUSTER INTERNET"));
        assertEquals("Mobilität", this.categoryOf(categoryByText, "Kartenumsatz|Bahn Beispiel"));
    }

    @Test
    void rejectsWrongFormat() {
        final int giro = this.createAccount("Giro falsch", "DE75512108001245126199", "SPARKASSE_CSV_CAMT_V2");
        this.importFile(giro, "trade-republic.csv", 400);
    }

    private String categoryOf(final Map<String, String> categories, final String keyStart) {
        return categories.entrySet().stream()
                .filter(entry -> entry.getKey().startsWith(keyStart))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse("keine");
    }

    private int createAccount(final String name, final String iban, final String format) {
        return given().contentType(ContentType.JSON)
                .body(Optional.ofNullable(iban)
                        .<Map<String, String>>map(value -> Map.of("name", name, "iban", value, "bankFormat", format))
                        .orElse(Map.of("name", name, "bankFormat", format)))
                .when().post("/api/accounts")
                .then().statusCode(201)
                .extract().path("id");
    }

    private io.restassured.response.ValidatableResponse importFile(final int accountId, final String file) {
        return this.importFile(accountId, file, 200);
    }

    private io.restassured.response.ValidatableResponse importFile(final int accountId, final String file,
            final int status) {
        return given().multiPart("file", this.resource(file))
                .when().post("/api/accounts/" + accountId + "/import")
                .then().statusCode(status);
    }

    private File resource(final String name) {
        try {
            return new File(this.getClass().getResource("/import/" + name).toURI());
        } catch (final URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }
}
