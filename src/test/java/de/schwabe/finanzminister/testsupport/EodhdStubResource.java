package de.schwabe.finanzminister.testsupport;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import java.util.Map;

/**
 * Points the app at an {@link EodhdStub} and allows three provider calls per refresh.
 */
public class EodhdStubResource implements QuarkusTestResourceLifecycleManager {

    public static final int MAX_CALLS = 3;

    private EodhdStub stub;

    @Override
    public Map<String, String> start() {
        this.stub = EodhdStub.start();
        return Map.of("finanzminister.prices.eodhd.url", this.stub.url(),
                "finanzminister.prices.max-calls-per-refresh", String.valueOf(MAX_CALLS));
    }

    @Override
    public void stop() {
        this.stub.close();
    }
}
