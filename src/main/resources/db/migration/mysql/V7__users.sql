-- Users for HTTP Basic authentication (MySQL variant of postgresql/V7__users.sql).
-- Every account, contract, budget and user rule belongs to one user.
-- The initial admin gets no password here: the application sets it at startup (see AdminBootstrap).
-- Existing data is assigned to this admin.

CREATE TABLE app_user (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    username       VARCHAR(60)  NOT NULL,
    password_hash  VARCHAR(100),
    role           VARCHAR(20)  NOT NULL,
    created_at     DATETIME(6)  NOT NULL,
    CONSTRAINT uq_app_user_username UNIQUE (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_as_cs;

INSERT INTO app_user (username, password_hash, role, created_at) VALUES ('admin', NULL, 'admin', CURRENT_TIMESTAMP(6));

SET @admin_id = (SELECT id FROM app_user WHERE username = 'admin');

-- Accounts: the IBAN is unique per user, so two users can each add a shared joint account.
ALTER TABLE account ADD COLUMN user_id BIGINT;
UPDATE account SET user_id = @admin_id;
ALTER TABLE account MODIFY user_id BIGINT NOT NULL;
ALTER TABLE account DROP INDEX iban;
ALTER TABLE account ADD CONSTRAINT uq_account_user_iban UNIQUE (user_id, iban);
ALTER TABLE account ADD CONSTRAINT fk_account_user FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE;

-- Contracts: the detection key is unique per user.
ALTER TABLE contract ADD COLUMN user_id BIGINT;
UPDATE contract SET user_id = @admin_id;
ALTER TABLE contract MODIFY user_id BIGINT NOT NULL;
ALTER TABLE contract DROP INDEX uq_contract_detection_key;
ALTER TABLE contract ADD CONSTRAINT uq_contract_user_detection_key UNIQUE (user_id, detection_key);
ALTER TABLE contract ADD CONSTRAINT fk_contract_user FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE;

-- Budgets: one budget per category and user. The foreign key on category_id needs its own index
-- before the old unique index can be dropped.
ALTER TABLE budget ADD COLUMN user_id BIGINT;
UPDATE budget SET user_id = @admin_id;
ALTER TABLE budget MODIFY user_id BIGINT NOT NULL;
CREATE INDEX ix_budget_category ON budget (category_id);
ALTER TABLE budget DROP INDEX category_id;
ALTER TABLE budget ADD CONSTRAINT uq_budget_user_category UNIQUE (user_id, category_id);
ALTER TABLE budget ADD CONSTRAINT fk_budget_user FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE;

-- Rules: user_id = NULL marks a default rule shared by all users (seeded in V2/V3, priority 50).
-- Rules created from the UI (priority 10) belong to the admin.
ALTER TABLE category_rule ADD COLUMN user_id BIGINT;
UPDATE category_rule SET user_id = @admin_id WHERE priority = 10;
ALTER TABLE category_rule ADD CONSTRAINT fk_category_rule_user FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE;
