-- Sparkasse exports salary credits with the booking text "LOHN  GEHALT" (sometimes with one space),
-- which the VR Bank rule "Lohn/Gehalt/Rente" (V10) does not match.

INSERT INTO category_rule (category_id, field, match_type, pattern, priority, created_at)
SELECT c.id, 'BOOKING_TEXT', 'REGEX', '^lohn\s+gehalt', 50, NOW()
FROM category c
WHERE c.code = 'SALARY';
