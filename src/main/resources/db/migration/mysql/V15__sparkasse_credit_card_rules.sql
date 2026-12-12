-- Sparkasse credit card default rules (MySQL variant of postgresql/V15__sparkasse_credit_card_rules.sql).
-- The monthly settlement from the giro account is a transfer between own accounts
-- (the giro side is already covered by 'EIGENE KREDITKARTENABRECHN.'), the card price is a bank fee.

INSERT INTO category_rule (category_id, field, match_type, pattern, priority, created_at)
SELECT c.id, 'BOOKING_TEXT', 'EQUALS', 'Einzug des Rechnungsbetrages', 50, NOW()
FROM category c
WHERE c.code = 'TRANSFERS';

INSERT INTO category_rule (category_id, field, match_type, pattern, priority, created_at)
SELECT c.id, 'BOOKING_TEXT', 'EQUALS', 'KARTENPREIS', 50, NOW()
FROM category c
WHERE c.code = 'BANK_FEES';
