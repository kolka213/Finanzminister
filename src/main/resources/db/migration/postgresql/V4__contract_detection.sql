-- Automatische Vertragserkennung: stabiler Schlüssel je Vertrag und Möglichkeit, Fehlerkennungen auszublenden

ALTER TABLE contract ADD COLUMN detection_key VARCHAR(200);
ALTER TABLE contract ADD COLUMN ignored BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE contract ADD CONSTRAINT uq_contract_detection_key UNIQUE (detection_key);

CREATE INDEX ix_booking_contract ON booking (contract_id);
