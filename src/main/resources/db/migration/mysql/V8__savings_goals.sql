-- Savings goals (MySQL variant of postgresql/V8__savings_goals.sql): a target amount, optionally with a
-- target date. Progress comes either from a linked account's balance or from a manually tracked saved amount.

CREATE TABLE savings_goal (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id        BIGINT         NOT NULL,
    name           VARCHAR(100)   NOT NULL,
    target_amount  DECIMAL(15, 2) NOT NULL,
    target_date    DATE,
    account_id     BIGINT,
    saved_amount   DECIMAL(15, 2) NOT NULL DEFAULT 0,
    created_at     DATETIME(6)    NOT NULL,
    CONSTRAINT fk_savings_goal_user FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_savings_goal_account FOREIGN KEY (account_id) REFERENCES account (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_as_cs;
