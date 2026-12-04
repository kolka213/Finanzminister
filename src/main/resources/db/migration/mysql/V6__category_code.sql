-- Stable code for the default categories (from V2 and V3) so the UI can show their name in the user's language.
-- Categories created or renamed by the user keep code = null and are shown as stored.

ALTER TABLE category ADD COLUMN code VARCHAR(40) UNIQUE;

UPDATE category SET code = CASE name
    WHEN 'Gehalt & Einkommen' THEN 'SALARY'
    WHEN 'Vermietung' THEN 'RENTAL_INCOME'
    WHEN 'Erstattungen' THEN 'REFUNDS'
    WHEN 'Sonstige Einnahmen' THEN 'OTHER_INCOME'
    WHEN 'Wohnen & Kredit' THEN 'HOUSING'
    WHEN 'Energie & Nebenkosten' THEN 'UTILITIES'
    WHEN 'Versicherungen' THEN 'INSURANCE'
    WHEN 'Lebensmittel' THEN 'GROCERIES'
    WHEN 'Shopping' THEN 'SHOPPING'
    WHEN 'Abos & Streaming' THEN 'SUBSCRIPTIONS'
    WHEN 'Software & Internet' THEN 'SOFTWARE'
    WHEN 'Mobilität' THEN 'MOBILITY'
    WHEN 'Gesundheit & Sport' THEN 'HEALTH'
    WHEN 'Freizeit & Urlaub' THEN 'LEISURE'
    WHEN 'Steuern & Abgaben' THEN 'TAXES'
    WHEN 'Bankgebühren' THEN 'BANK_FEES'
    WHEN 'Bargeld' THEN 'CASH'
    WHEN 'Sonstige Ausgaben' THEN 'OTHER_EXPENSES'
    WHEN 'Umbuchung & Sparen' THEN 'TRANSFERS'
    WHEN 'Wertpapiere & Sparpläne' THEN 'INVESTMENTS'
    WHEN 'Zinsen & Dividenden' THEN 'INTEREST_DIVIDENDS'
    WHEN 'Essen & Trinken' THEN 'EATING_OUT'
END
WHERE name IN (
    'Gehalt & Einkommen',
    'Vermietung',
    'Erstattungen',
    'Sonstige Einnahmen',
    'Wohnen & Kredit',
    'Energie & Nebenkosten',
    'Versicherungen',
    'Lebensmittel',
    'Shopping',
    'Abos & Streaming',
    'Software & Internet',
    'Mobilität',
    'Gesundheit & Sport',
    'Freizeit & Urlaub',
    'Steuern & Abgaben',
    'Bankgebühren',
    'Bargeld',
    'Sonstige Ausgaben',
    'Umbuchung & Sparen',
    'Wertpapiere & Sparpläne',
    'Zinsen & Dividenden',
    'Essen & Trinken'
);
