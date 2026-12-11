package de.schwabe.finanzminister.portfolio.price;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import de.schwabe.finanzminister.testsupport.EodhdStub;
import de.schwabe.finanzminister.testsupport.EodhdStubResource;
import de.schwabe.finanzminister.testsupport.TestUser;
import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Fetching prices with the user's own API key, against {@link EodhdStub} with a budget of
 * {@value EodhdStubResource#MAX_CALLS} calls per refresh. Each test runs as a fresh user.
 */
@QuarkusTest
@WithTestResource(EodhdStubResource.class)
class PriceRefreshTest {

    private static final String KEY = "my-secret-eodhd-key";
    private static final String UNKNOWN_ISIN = "US000UNKNWN4";

    @Test
    void refreshFetchesPricesWithinTheBudgetAndContinuesNextTime() {
        final TestUser user = TestUser.create();
        this.importHoldings(user);
        this.saveProvider(user, KEY).statusCode(200)
                .body("provider", equalTo("EODHD"))
                .body("keyHint", equalTo("…-key"))
                .body(not(containsString(KEY)));

        // Holdings in ISIN order: the stock needs search + end-of-day (2 calls), the ETF's search brings its
        // price (1 call); the budget of 3 is used up before the unknown ISIN.
        user.request().when().post("/api/portfolio/prices/refresh")
                .then().statusCode(200)
                .body("updated", equalTo(2))
                .body("notFound", equalTo(0))
                .body("remaining", equalTo(1))
                .body("error", nullValue());

        user.request().when().get("/api/portfolio")
                .then().statusCode(200)
                .body("holdings.find { it.isin == '" + EodhdStub.ETF_ISIN + "' }.price", equalTo(75.5f))
                .body("holdings.find { it.isin == '" + EodhdStub.ETF_ISIN + "' }.priceSource", equalTo("MARKET"))
                .body("holdings.find { it.isin == '" + EodhdStub.ETF_ISIN + "' }.priceDate",
                        equalTo(EodhdStub.CLOSE_DATE))
                .body("holdings.find { it.isin == '" + EodhdStub.STOCK_ISIN + "' }.price", equalTo(11.25f))
                .body("holdings.find { it.isin == '" + EodhdStub.STOCK_ISIN + "' }.value", equalTo(45.0f));

        // Fresh prices are skipped; only the unknown ISIN is left, and the provider does not know it.
        user.request().when().post("/api/portfolio/prices/refresh")
                .then().statusCode(200)
                .body("updated", equalTo(0))
                .body("notFound", equalTo(1))
                .body("remaining", equalTo(0));

        // The unknown ISIN is cached, so another refresh needs no call at all.
        user.request().when().post("/api/portfolio/prices/refresh")
                .then().statusCode(200)
                .body("notFound", equalTo(1))
                .body("remaining", equalTo(0));

        user.request().when().get("/api/portfolio/price-provider")
                .then().statusCode(200)
                .body("lastRefreshAt", notNullValue())
                .body("lastError", nullValue());
    }

    @Test
    void usersOwnPriceOfTheSameDayIsKept() {
        final TestUser user = TestUser.create();
        this.importHoldings(user);
        user.request().contentType(ContentType.JSON)
                .body(Map.of("price", 80, "date", EodhdStub.CLOSE_DATE))
                .when().put("/api/portfolio/prices/" + EodhdStub.ETF_ISIN)
                .then().statusCode(204);
        this.saveProvider(user, KEY).statusCode(200);
        user.request().when().post("/api/portfolio/prices/refresh").then().statusCode(200);

        user.request().when().get("/api/portfolio")
                .then().statusCode(200)
                .body("holdings.find { it.isin == '" + EodhdStub.ETF_ISIN + "' }.price", equalTo(80.0f))
                .body("holdings.find { it.isin == '" + EodhdStub.ETF_ISIN + "' }.priceSource", equalTo("MANUAL"));
    }

    @Test
    void rejectedKeyAndUsedUpLimitAreReported() {
        final TestUser user = TestUser.create();
        this.importHoldings(user);
        this.saveProvider(user, EodhdStub.INVALID_KEY).statusCode(200);
        user.request().when().post("/api/portfolio/prices/refresh")
                .then().statusCode(200)
                .body("updated", equalTo(0))
                .body("remaining", equalTo(3))
                .body("error", equalTo("INVALID_KEY"));
        user.request().when().get("/api/portfolio/price-provider")
                .then().statusCode(200)
                .body("lastError", equalTo("INVALID_KEY"));

        // A new key clears the old error.
        this.saveProvider(user, EodhdStub.EXHAUSTED_KEY).statusCode(200).body("lastError", nullValue());
        user.request().when().post("/api/portfolio/prices/refresh")
                .then().statusCode(200)
                .body("error", equalTo("LIMIT_REACHED"));
    }

    @Test
    void providerNeedsAKeyAndCanBeRemoved() {
        final TestUser user = TestUser.create();
        user.request().when().get("/api/portfolio/price-provider")
                .then().statusCode(200)
                .body("provider", nullValue())
                .body("keyHint", nullValue());
        user.request().when().post("/api/portfolio/prices/refresh")
                .then().statusCode(400)
                .body("code", equalTo("PRICE_PROVIDER_NOT_CONFIGURED"));
        this.saveProvider(user, " ").statusCode(400).body("code", equalTo("PRICE_PROVIDER_KEY_MISSING"));

        this.saveProvider(user, KEY).statusCode(200);
        // Saving without a key keeps the stored one.
        this.saveProvider(user, null).statusCode(200).body("keyHint", equalTo("…-key"));

        user.request().when().delete("/api/portfolio/price-provider").then().statusCode(204);
        user.request().when().get("/api/portfolio/price-provider")
                .then().statusCode(200)
                .body("provider", nullValue());
    }

    private ValidatableResponse saveProvider(final TestUser user, final String key) {
        final Map<String, Object> body = new HashMap<>();
        body.put("provider", "EODHD");
        body.put("apiKey", key);
        return user.request().contentType(ContentType.JSON).body(body)
                .when().put("/api/portfolio/price-provider")
                .then();
    }

    /**
     * Holds 10 ETF shares, 4 shares of the stock and a security the provider does not know.
     */
    private void importHoldings(final TestUser user) {
        final int account = user.request().contentType(ContentType.JSON)
                .body(Map.of("name", "Broker", "bankFormat", "TRADE_REPUBLIC_CSV"))
                .when().post("/api/accounts")
                .then().statusCode(201).extract().path("id");
        final String csv = String.join("\n",
                "\"datetime\",\"date\",\"account_type\",\"category\",\"type\",\"asset_class\",\"name\",\"symbol\","
                        + "\"shares\",\"price\",\"amount\",\"fee\",\"tax\",\"currency\",\"original_amount\","
                        + "\"original_currency\",\"fx_rate\",\"description\",\"transaction_id\","
                        + "\"counterparty_name\",\"counterparty_iban\",\"payment_reference\",\"mcc_code\"",
                this.buy("2026-01-05", "Test World ETF", EodhdStub.ETF_ISIN, "10", "50.00", "-500.00", "rf-1"),
                this.buy("2026-01-06", "Test Stock AG", EodhdStub.STOCK_ISIN, "4", "10.00", "-40.00", "rf-2"),
                this.buy("2026-01-07", "Unknown Corp", UNKNOWN_ISIN, "1", "100.00", "-100.00", "rf-3"));
        user.request().multiPart("file", "trades.csv", csv.getBytes(StandardCharsets.UTF_8))
                .when().post("/api/accounts/" + account + "/import")
                .then().statusCode(200);
    }

    private String buy(final String date, final String name, final String isin, final String shares,
            final String price, final String amount, final String id) {
        return "\"" + date + "T10:00:00.000Z\",\"" + date + "\",\"DEFAULT\",\"TRADING\",\"BUY\",\"STOCK\",\""
                + name + "\",\"" + isin + "\",\"" + shares + "\",\"" + price + "\",\"" + amount
                + "\",\"\",\"\",\"EUR\",\"\",\"\",\"\",\"Buy trade " + isin + "\",\"" + id + "\",\"\",\"\",\"\",\"\"";
    }
}
