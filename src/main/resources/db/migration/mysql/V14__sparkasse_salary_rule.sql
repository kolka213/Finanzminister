-- Sparkasse salary booking text (MySQL variant of postgresql/V14__sparkasse_salary_rule.sql).

INSERT INTO category_rule (category_id, field, match_type, pattern, priority, created_at)
SELECT c.id, 'BOOKING_TEXT', 'REGEX', '^lohn\\s+gehalt', 50, NOW()
FROM category c
WHERE c.code = 'SALARY';
