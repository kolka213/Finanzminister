package de.schwabe.finanzminister.portfolio;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import de.schwabe.finanzminister.user.Role;
import de.schwabe.finanzminister.user.User;
import de.schwabe.finanzminister.user.UserRepository;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.io.File;
import java.net.URISyntaxException;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Runs as its own user, so trades and balances imported by other tests do not change the figures.
 */
@QuarkusTest
class PortfolioResourceTest {

    private static final String USERNAME = "portfolio-tester";

    @Inject
    UserRepository userRepository;

    @BeforeEach
    @Transactional
    void createUser() {
        this.userRepository.findByUsername(USERNAME).orElseGet(() -> {
            final User user = new User(USERNAME, null, Role.USER);
            this.userRepository.persist(user);
            return user;
        });
    }

    @Test
    @TestSecurity(user = USERNAME, roles = Role.USER)
    void calculatesHoldingsAndNetWorthFromTrades() {
        final int account = given().contentType(ContentType.JSON)
                .body(Map.of("name", "Broker", "bankFormat", "TRADE_REPUBLIC_CSV"))
                .when().post("/api/accounts")
                .then().statusCode(201).extract().path("id");
        given().multiPart("file", this.resource("trade-republic-portfolio.csv"))
                .when().post("/api/accounts/" + account + "/import")
                .then().statusCode(200);
        given().contentType(ContentType.JSON)
                .body(Map.of("balance", 446, "balanceDate", "2026-04-30"))
                .when().put("/api/accounts/" + account + "/balance")
                .then().statusCode(200);

        // The stock was sold completely; the ETF is valuated with the latest execution price (sale at 70).
        given().when().get("/api/portfolio")
                .then().statusCode(200)
                .body("holdings.size()", equalTo(1))
                .body("holdings[0].isin", equalTo("IE0TESTETF01"))
                .body("holdings[0].name", equalTo("Test World ETF"))
                .body("holdings[0].quantity", equalTo(12.0f))
                .body("holdings[0].netInvested", equalTo(594.0f))
                .body("holdings[0].price", equalTo(70.0f))
                .body("holdings[0].priceSource", equalTo("TRADE"))
                .body("holdings[0].value", equalTo(840.0f))
                .body("gain", equalTo(246.0f));

        given().contentType(ContentType.JSON)
                .body(Map.of("price", 80, "date", "2026-04-15"))
                .when().put("/api/portfolio/prices/IE0TESTETF01")
                .then().statusCode(204);
        given().contentType(ContentType.JSON)
                .body(Map.of("price", 80))
                .when().put("/api/portfolio/prices/not-an-isin")
                .then().statusCode(400);

        given().when().get("/api/portfolio")
                .then().statusCode(200)
                .body("holdings[0].price", equalTo(80.0f))
                .body("holdings[0].priceSource", equalTo("MANUAL"))
                .body("holdings[0].priceDate", equalTo("2026-04-15"))
                .body("value", equalTo(960.0f));

        given().queryParam("from", "2026-01").queryParam("to", "2026-04")
                .when().get("/api/portfolio/net-worth")
                .then().statusCode(200)
                .body("size()", equalTo(4))
                .body("[0].cash", equalTo(299.0f))
                .body("[0].securities", equalTo(700.0f))
                .body("[0].total", equalTo(999.0f))
                .body("[1].cash", equalTo(-1.0f))
                .body("[1].securities", equalTo(1100.0f))
                .body("[2].securities", equalTo(1040.0f))
                .body("[3].date", equalTo("2026-04-30"))
                .body("[3].securities", equalTo(960.0f))
                .body("[3].total", equalTo(1406.0f));
    }

    private File resource(final String name) {
        try {
            return new File(this.getClass().getResource("/import/" + name).toURI());
        } catch (final URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }
}
