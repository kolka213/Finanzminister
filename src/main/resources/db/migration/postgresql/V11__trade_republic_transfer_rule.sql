-- Money sent to Trade Republic (savings plan direct debits, transfers to the clearing account) is saving,
-- not spending. A direct debit names Trade Republic as counterparty but usually not the user's own
-- Trade Republic IBAN, so the own-account detection cannot catch it.
-- Priority 60 keeps the Trade Republic booking-type rules (BUY, INTEREST_PAYMENT, ...) ahead of it.

INSERT INTO category_rule (category_id, field, match_type, pattern, priority, created_at)
SELECT c.id, 'COUNTERPARTY_NAME', 'REGEX', 'trade republic', 60, NOW()
FROM category c
WHERE c.code = 'TRANSFERS';
