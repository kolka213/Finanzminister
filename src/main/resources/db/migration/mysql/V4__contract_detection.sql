-- Automatic contract detection: a stable key per contract and a way to hide false positives

ALTER TABLE contract ADD COLUMN detection_key VARCHAR(200);
ALTER TABLE contract ADD COLUMN ignored BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE contract ADD CONSTRAINT uq_contract_detection_key UNIQUE (detection_key);

CREATE INDEX ix_booking_contract ON booking (contract_id);
