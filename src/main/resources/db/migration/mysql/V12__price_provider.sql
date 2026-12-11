-- Prices fetched from a market data provider (MySQL variant of postgresql/V12__price_provider.sql).
-- source is MANUAL (entered by the user) or MARKET (fetched with the user's API key);
-- fetched_at is when a MARKET price was last fetched, so a refresh skips prices that are still fresh.
ALTER TABLE security_price ADD COLUMN source VARCHAR(10) NOT NULL DEFAULT 'MANUAL';
ALTER TABLE security_price ADD COLUMN fetched_at DATETIME(6);

-- Market data provider of a user (bring your own key): at most one per user.
-- last_error is the reason the last refresh stopped (INVALID_KEY, LIMIT_REACHED, UNAVAILABLE), if any.
CREATE TABLE price_provider_setting (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    provider        VARCHAR(20)  NOT NULL,
    api_key         VARCHAR(200) NOT NULL,
    last_refresh_at DATETIME(6),
    last_error      VARCHAR(30),
    CONSTRAINT uq_price_provider_setting_user UNIQUE (user_id),
    CONSTRAINT fk_price_provider_setting_user FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_as_cs;

-- Symbol of a security (by ISIN) at a provider, shared by all users since it is public data.
-- symbol is null if the provider has no euro listing of the ISIN; such lookups are retried after a while.
CREATE TABLE security_symbol (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    provider    VARCHAR(20) NOT NULL,
    isin        VARCHAR(12) NOT NULL,
    symbol      VARCHAR(40),
    resolved_at DATETIME(6) NOT NULL,
    CONSTRAINT uq_security_symbol_provider_isin UNIQUE (provider, isin)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_as_cs;
