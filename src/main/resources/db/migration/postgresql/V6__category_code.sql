-- Stable code for the default categories (from V2 and V3) so the UI can show their name in the user's language.
-- Categories created or renamed by the user keep code = null and are shown as stored.

ALTER TABLE category ADD COLUMN code VARCHAR(40) UNIQUE;

UPDATE category SET code = c.code
FROM (VALUES
    ('Gehalt & Einkommen',      'SALARY'),
    ('Vermietung',              'RENTAL_INCOME'),
    ('Erstattungen',            'REFUNDS'),
    ('Sonstige Einnahmen',      'OTHER_INCOME'),
    ('Wohnen & Kredit',         'HOUSING'),
    ('Energie & Nebenkosten',   'UTILITIES'),
    ('Versicherungen',          'INSURANCE'),
    ('Lebensmittel',            'GROCERIES'),
    ('Shopping',                'SHOPPING'),
    ('Abos & Streaming',        'SUBSCRIPTIONS'),
    ('Software & Internet',     'SOFTWARE'),
    ('Mobilität',               'MOBILITY'),
    ('Gesundheit & Sport',      'HEALTH'),
    ('Freizeit & Urlaub',       'LEISURE'),
    ('Steuern & Abgaben',       'TAXES'),
    ('Bankgebühren',            'BANK_FEES'),
    ('Bargeld',                 'CASH'),
    ('Sonstige Ausgaben',       'OTHER_EXPENSES'),
    ('Umbuchung & Sparen',      'TRANSFERS'),
    ('Wertpapiere & Sparpläne', 'INVESTMENTS'),
    ('Zinsen & Dividenden',     'INTEREST_DIVIDENDS'),
    ('Essen & Trinken',         'EATING_OUT')
) AS c(name, code)
WHERE category.name = c.name;
