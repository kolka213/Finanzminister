-- Refund links (MySQL variant of postgresql/V12__refund_links.sql): an expense paid in advance and the refunds
-- that paid it back (e.g. flights paid by card and reimbursed by a family member). The linked amounts net out
-- of income and expenses; a remainder stays. A link groups any number of debits and credits of one user (n:m).
CREATE TABLE refund_link (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT      NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    CONSTRAINT fk_refund_link_user FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_as_cs;

-- netted_amount is the part of the booking that is offset by the other side of its link. It has the sign of
-- the amount and is recalculated whenever a link changes; income and expenses count amount - netted_amount.
ALTER TABLE booking ADD COLUMN refund_link_id BIGINT;
ALTER TABLE booking ADD COLUMN netted_amount DECIMAL(15, 2) NOT NULL DEFAULT 0;
ALTER TABLE booking ADD CONSTRAINT fk_booking_refund_link FOREIGN KEY (refund_link_id) REFERENCES refund_link (id)
    ON DELETE SET NULL;

CREATE INDEX ix_booking_refund_link ON booking (refund_link_id);
