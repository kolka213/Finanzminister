-- Base schema for Finanzminister (MySQL 8 variant of postgresql/V1__schema.sql).
-- utf8mb4_0900_as_cs keeps comparisons and unique keys case- and accent-sensitive, as in PostgreSQL.
-- InnoDB ignores inline REFERENCES, so foreign keys are declared as table constraints.

CREATE TABLE account (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(120)  NOT NULL,
    iban         VARCHAR(34)   UNIQUE,
    bank_format  VARCHAR(40)   NOT NULL,
    currency     VARCHAR(3)    NOT NULL DEFAULT 'EUR',
    created_at   DATETIME(6)   NOT NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_as_cs;

CREATE TABLE category (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(80)  NOT NULL,
    kind       VARCHAR(20)  NOT NULL,
    parent_id  BIGINT,
    color      VARCHAR(7)   NOT NULL DEFAULT '#888888',
    CONSTRAINT uq_category_name UNIQUE (name),
    CONSTRAINT fk_category_parent FOREIGN KEY (parent_id) REFERENCES category (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_as_cs;

CREATE TABLE contract (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    name               VARCHAR(120)   NOT NULL,
    counterparty_name  VARCHAR(200),
    creditor_id        VARCHAR(40),
    mandate_reference  VARCHAR(80),
    expected_amount    DECIMAL(15, 2) NOT NULL,
    billing_interval   VARCHAR(20)    NOT NULL,
    category_id        BIGINT,
    active             BOOLEAN        NOT NULL DEFAULT TRUE,
    first_seen         DATE,
    last_seen          DATE,
    CONSTRAINT fk_contract_category FOREIGN KEY (category_id) REFERENCES category (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_as_cs;

CREATE TABLE booking (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_id            BIGINT         NOT NULL,
    booking_date          DATE           NOT NULL,
    value_date            DATE,
    amount                DECIMAL(15, 2) NOT NULL,
    currency              VARCHAR(3)     NOT NULL DEFAULT 'EUR',
    booking_text          VARCHAR(80),
    purpose               TEXT,
    counterparty_name     VARCHAR(200),
    counterparty_iban     VARCHAR(34),
    counterparty_bic      VARCHAR(11),
    creditor_id           VARCHAR(40),
    mandate_reference     VARCHAR(80),
    end_to_end_reference  VARCHAR(80),
    mcc_code              VARCHAR(4),
    status                VARCHAR(20)    NOT NULL,
    category_id           BIGINT,
    category_manual       BOOLEAN        NOT NULL DEFAULT FALSE,
    contract_id           BIGINT,
    fingerprint           VARCHAR(64)    NOT NULL,
    imported_at           DATETIME(6)    NOT NULL,
    CONSTRAINT uq_booking_fingerprint UNIQUE (account_id, fingerprint),
    CONSTRAINT fk_booking_account FOREIGN KEY (account_id) REFERENCES account (id) ON DELETE CASCADE,
    CONSTRAINT fk_booking_category FOREIGN KEY (category_id) REFERENCES category (id),
    CONSTRAINT fk_booking_contract FOREIGN KEY (contract_id) REFERENCES contract (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_as_cs;

CREATE INDEX ix_booking_account_date ON booking (account_id, booking_date DESC);
CREATE INDEX ix_booking_category ON booking (category_id);

CREATE TABLE category_rule (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_id  BIGINT       NOT NULL,
    field        VARCHAR(30)  NOT NULL,
    match_type   VARCHAR(20)  NOT NULL,
    pattern      VARCHAR(200) NOT NULL,
    priority     INTEGER      NOT NULL DEFAULT 100,
    created_at   DATETIME(6)  NOT NULL,
    CONSTRAINT fk_category_rule_category FOREIGN KEY (category_id) REFERENCES category (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_as_cs;

CREATE TABLE budget (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_id    BIGINT         NOT NULL UNIQUE,
    monthly_limit  DECIMAL(15, 2) NOT NULL,
    created_at     DATETIME(6)    NOT NULL,
    CONSTRAINT fk_budget_category FOREIGN KEY (category_id) REFERENCES category (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_as_cs;
