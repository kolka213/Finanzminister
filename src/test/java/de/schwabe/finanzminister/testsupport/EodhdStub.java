package de.schwabe.finanzminister.testsupport;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * Local stand-in for the EODHD API with fixed answers, so tests never call the real service.
 *
 * <ul>
 *   <li>{@value #ETF_ISIN}: listed in London (GBX), Frankfurt and Xetra; the search returns the previous close
 *       ({@value #ETF_CLOSE} on {@value #CLOSE_DATE} on Xetra)</li>
 *   <li>{@value #STOCK_ISIN}: listed on Xetra as {@code TSA.XETRA}, the search returns no price, the end-of-day
 *       endpoint does ({@value #STOCK_CLOSE} on {@value #CLOSE_DATE})</li>
 *   <li>any other ISIN: not found</li>
 *   <li>API key {@value #INVALID_KEY}: 401, key {@value #EXHAUSTED_KEY}: 402 (daily limit used up)</li>
 * </ul>
 */
public final class EodhdStub implements AutoCloseable {

    public static final String ETF_ISIN = "IE0TESTETF01";
    public static final String STOCK_ISIN = "DE000TEST0A3";
    public static final String CLOSE_DATE = "2026-12-10";
    public static final String ETF_CLOSE = "75.5";
    public static final String STOCK_CLOSE = "11.25";
    public static final String INVALID_KEY = "invalid-key";
    public static final String EXHAUSTED_KEY = "exhausted-key";

    private final HttpServer server;
    private final List<String> requests = new CopyOnWriteArrayList<>();

    private EodhdStub(final HttpServer server) {
        this.server = server;
    }

    public static EodhdStub start() {
        try {
            final HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            final EodhdStub stub = new EodhdStub(server);
            server.createContext("/api/", stub::handle);
            server.start();
            return stub;
        } catch (final IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public String url() {
        return "http://127.0.0.1:" + this.server.getAddress().getPort() + "/api";
    }

    /**
     * Paths of the requests received so far, without the query.
     */
    public List<String> requests() {
        return List.copyOf(this.requests);
    }

    @Override
    public void close() {
        this.server.stop(0);
    }

    private void handle(final HttpExchange exchange) throws IOException {
        final URI uri = exchange.getRequestURI();
        final String path = uri.getPath().substring("/api".length());
        this.requests.add(path);
        final Map<String, String> query = Arrays.stream(Optional.ofNullable(uri.getQuery()).orElse("").split("&"))
                .map(parameter -> parameter.split("=", 2))
                .filter(pair -> pair.length == 2)
                .collect(Collectors.toMap(pair -> pair[0], pair -> pair[1], (a, b) -> b));
        final String key = query.getOrDefault("api_token", "");
        if (INVALID_KEY.equals(key)) {
            this.respond(exchange, 401, "Unauthenticated");
        } else if (EXHAUSTED_KEY.equals(key)) {
            this.respond(exchange, 402, "You exceeded your daily API requests limit");
        } else if (("/search/" + ETF_ISIN).equals(path)) {
            this.respond(exchange, 200, """
                    [{"Code":"TETF","Exchange":"LSE","Name":"Test World ETF","Currency":"GBX","ISIN":"%1$s",
                      "isPrimary":true,"previousClose":6400,"previousCloseDate":"%2$s"},
                     {"Code":"TETF","Exchange":"F","Name":"Test World ETF","Currency":"EUR","ISIN":"%1$s",
                      "isPrimary":false,"previousClose":75.1,"previousCloseDate":"%2$s"},
                     {"Code":"TETF","Exchange":"XETRA","Name":"Test World ETF","Currency":"EUR","ISIN":"%1$s",
                      "isPrimary":false,"previousClose":%3$s,"previousCloseDate":"%2$s"}]
                    """.formatted(ETF_ISIN, CLOSE_DATE, ETF_CLOSE));
        } else if (("/search/" + STOCK_ISIN).equals(path)) {
            this.respond(exchange, 200, """
                    [{"Code":"TSA","Exchange":"XETRA","Name":"Test Stock AG","Currency":"EUR","ISIN":"%s"}]
                    """.formatted(STOCK_ISIN));
        } else if ("/eod/TSA.XETRA".equals(path)) {
            this.respond(exchange, 200, """
                    [{"date":"2026-12-09","open":10.9,"close":10.95,"volume":100},
                     {"date":"%s","open":11,"close":%s,"volume":120}]
                    """.formatted(CLOSE_DATE, STOCK_CLOSE));
        } else if (path.startsWith("/search/")) {
            this.respond(exchange, 200, "[]");
        } else {
            this.respond(exchange, 404, "Ticker Not Found.");
        }
    }

    private void respond(final HttpExchange exchange, final int status, final String body) throws IOException {
        final byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }
}
