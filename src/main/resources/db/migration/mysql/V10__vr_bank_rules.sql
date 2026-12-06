-- Default rules for VR Bank booking types (MySQL variant of postgresql/V10__vr_bank_rules.sql).
-- "Abschluss" is already covered by the Sparkasse rule for ABSCHLUSS (rules ignore case).
-- Categories are looked up by their stable code, so renamed default categories still match.

INSERT INTO category_rule (category_id, field, match_type, pattern, priority, created_at)
SELECT c.id, 'BOOKING_TEXT', 'EQUALS', 'Auszahlung girocard', 50, NOW()
FROM category c
WHERE c.code = 'CASH';

INSERT INTO category_rule (category_id, field, match_type, pattern, priority, created_at)
SELECT c.id, 'BOOKING_TEXT', 'EQUALS', 'Lohn/Gehalt/Rente', 50, NOW()
FROM category c
WHERE c.code = 'SALARY';
