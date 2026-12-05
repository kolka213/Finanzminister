-- Securities trades (MySQL variant of postgresql/V9__portfolio.sql): a broker booking (buy or sell)
-- carries the traded security and quantity, so the portfolio holdings can be calculated from the bookings.
-- security_quantity is positive for buys and negative for sells; security_unit_price is the execution price.
ALTER TABLE booking ADD COLUMN security_isin VARCHAR(12);
ALTER TABLE booking ADD COLUMN security_name VARCHAR(200);
ALTER TABLE booking ADD COLUMN security_quantity DECIMAL(19, 6);
ALTER TABLE booking ADD COLUMN security_unit_price DECIMAL(19, 6);

CREATE INDEX ix_booking_security_isin ON booking (security_isin);

-- Prices entered by the user, one per security and day. The latest one valuates the holding.
CREATE TABLE security_price (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT         NOT NULL,
    isin        VARCHAR(12)    NOT NULL,
    price_date  DATE           NOT NULL,
    price       DECIMAL(19, 6) NOT NULL,
    CONSTRAINT uq_security_price_user_isin_date UNIQUE (user_id, isin, price_date),
    CONSTRAINT fk_security_price_user FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_as_cs;
