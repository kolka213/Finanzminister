-- Default categories, modelled on typical household budget books

INSERT INTO category (name, kind, color) VALUES
    ('Gehalt & Einkommen',        'INCOME',   '#2E7D32'),
    ('Vermietung',                'INCOME',   '#43A047'),
    ('Erstattungen',              'INCOME',   '#66BB6A'),
    ('Sonstige Einnahmen',        'INCOME',   '#81C784'),
    ('Wohnen & Kredit',           'EXPENSE',  '#5D4037'),
    ('Energie & Nebenkosten',     'EXPENSE',  '#F9A825'),
    ('Versicherungen',            'EXPENSE',  '#1565C0'),
    ('Lebensmittel',              'EXPENSE',  '#EF6C00'),
    ('Shopping',                  'EXPENSE',  '#AD1457'),
    ('Abos & Streaming',          'EXPENSE',  '#6A1B9A'),
    ('Software & Internet',       'EXPENSE',  '#00838F'),
    ('Mobilität',                 'EXPENSE',  '#455A64'),
    ('Gesundheit & Sport',        'EXPENSE',  '#C62828'),
    ('Freizeit & Urlaub',         'EXPENSE',  '#00897B'),
    ('Steuern & Abgaben',         'EXPENSE',  '#4E342E'),
    ('Bankgebühren',              'EXPENSE',  '#757575'),
    ('Bargeld',                   'EXPENSE',  '#9E9E9E'),
    ('Sonstige Ausgaben',         'EXPENSE',  '#BDBDBD'),
    ('Umbuchung & Sparen',        'TRANSFER', '#3949AB'),
    ('Wertpapiere & Sparpläne',   'TRANSFER', '#283593');
