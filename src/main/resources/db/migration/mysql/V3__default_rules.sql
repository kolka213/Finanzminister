-- More categories and default rules for automatic categorization (MySQL variant of postgresql/V3__default_rules.sql).
-- Lower priority wins. Rules created in the UI get priority 10.
-- Rules for expense categories only apply to debits, rules for income categories only to credits.
-- MySQL treats backslashes in string literals as escapes, so regex backslashes are doubled here.

INSERT INTO category (name, kind, color) VALUES
    ('Zinsen & Dividenden', 'INCOME',  '#558B2F'),
    ('Essen & Trinken',     'EXPENSE', '#D84315');

CREATE TEMPORARY TABLE default_rule (
    category_name VARCHAR(80),
    field         VARCHAR(30),
    match_type    VARCHAR(20),
    pattern       VARCHAR(200),
    priority      INTEGER
) DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_as_cs;

INSERT INTO default_rule VALUES
    -- Sparkasse booking types
    ('Bankgebühren',            'BOOKING_TEXT', 'EQUALS', 'ENTGELTABSCHLUSS', 50),
    ('Bankgebühren',            'BOOKING_TEXT', 'EQUALS', 'ABSCHLUSS', 50),
    ('Bargeld',                 'BOOKING_TEXT', 'EQUALS', 'BARGELDAUSZAHLUNG', 50),
    ('Wohnen & Kredit',         'BOOKING_TEXT', 'EQUALS', 'EINZUG RATE/ANNUITAET', 50),
    ('Umbuchung & Sparen',      'BOOKING_TEXT', 'EQUALS', 'EIGENE KREDITKARTENABRECHN.', 50),
    -- Trade Republic booking types
    ('Wertpapiere & Sparpläne', 'BOOKING_TEXT', 'EQUALS', 'BUY', 50),
    ('Wertpapiere & Sparpläne', 'BOOKING_TEXT', 'EQUALS', 'SELL', 50),
    ('Wertpapiere & Sparpläne', 'BOOKING_TEXT', 'EQUALS', 'BENEFITS_SAVEBACK', 50),
    ('Wertpapiere & Sparpläne', 'BOOKING_TEXT', 'EQUALS', 'IPO_SUBSCRIPTION', 50),
    ('Zinsen & Dividenden',     'BOOKING_TEXT', 'EQUALS', 'INTEREST_PAYMENT', 50),
    ('Zinsen & Dividenden',     'BOOKING_TEXT', 'EQUALS', 'DIVIDEND', 50),
    ('Umbuchung & Sparen',      'BOOKING_TEXT', 'EQUALS', 'CUSTOMER_INPAYMENT', 50),
    -- Subscriptions
    ('Abos & Streaming',        'PURPOSE', 'REGEX', '(amznprime|primevideo|netflix|spotify|disney|dazn|apple services|youtube premium|audible)', 60),
    ('Abos & Streaming',        'COUNTERPARTY_NAME', 'REGEX', '(netflix|spotify|disney|dazn|sky deutschland|audible)', 60),
    ('Software & Internet',     'PURPOSE', 'REGEX', 'ihr einkauf bei (jetbrains|linkedin|buhl|microsoft|adobe|google|github|openai|anthropic)', 60),
    -- Merchant category codes (MCC) on card payments
    ('Lebensmittel',            'MCC_CODE', 'REGEX', '^(5411|5412|5422|5441|5451|5462|5499)$', 70),
    ('Essen & Trinken',         'MCC_CODE', 'REGEX', '^(5811|5812|5813|5814)$', 70),
    ('Mobilität',               'MCC_CODE', 'REGEX', '^(4111|4112|4121|4131|4784|4789|5172|5511|5532|5533|5541|5542|7523|7538)$', 70),
    ('Gesundheit & Sport',      'MCC_CODE', 'REGEX', '^(5912|7941|7997|8011|8021|8031|8041|8042|8043|8049|8050|8062|8071|8099)$', 70),
    ('Freizeit & Urlaub',       'MCC_CODE', 'REGEX', '^(3[0-2][0-9]{2}|4411|4511|4722|7011|7012|7032|7033|7832|7922|7991|7996|7998|7999)$', 70),
    ('Software & Internet',     'MCC_CODE', 'REGEX', '^(4812|4814|4816|4899|5734|5817|5818|7372)$', 70),
    ('Abos & Streaming',        'MCC_CODE', 'REGEX', '^(5815|5816)$', 70),
    ('Bargeld',                 'MCC_CODE', 'REGEX', '^(6010|6011)$', 70),
    ('Shopping',                'MCC_CODE', 'REGEX', '^(5200|5211|5251|5261|5300|5309|5310|5311|5331|5399|5611|5621|5631|5641|5651|5655|5661|5691|5699|5712|5719|5722|5732|5733|5735|5932|5941|5942|5943|5945|5947|5948|5964|5977|5992|5995|5999)$', 70),
    -- Well-known payees
    ('Versicherungen',          'COUNTERPARTY_NAME', 'REGEX', '(versicherung|vorsorge|\\blife\\b|lebensvers|allianz|huk|ergo|axa|debeka|signal iduna|prismalife|generali|r\\+v)', 80),
    ('Energie & Nebenkosten',   'COUNTERPARTY_NAME', 'REGEX', '(strom|energie|energy|stadtwerke|e\\.on|vattenfall|teag|veolia|zweckverband|wasser|abwasser|entsorgung)', 80),
    ('Steuern & Abgaben',       'COUNTERPARTY_NAME', 'REGEX', '(finanzamt|^amt |gemeinde|stadtkasse|rundfunk|beitragsservice|bundeskasse)', 80),
    ('Lebensmittel',            'COUNTERPARTY_NAME', 'REGEX', '(rewe|edeka|lidl|aldi|netto|kaufland|penny|globus|famila|hit markt)', 80),
    ('Mobilität',               'COUNTERPARTY_NAME', 'REGEX', '(\\baral\\b|\\bshell\\b|\\besso\\b|totalenergies|\\bjet\\b|agip|deutsche bahn|db vertrieb|flixbus|uber)', 80),
    ('Mobilität',               'PURPOSE', 'REGEX', 'ihr einkauf bei (voi technology|tier mobility|lime|deutsche bahn|db vertrieb)', 80),
    ('Software & Internet',     'COUNTERPARTY_NAME', 'REGEX', '(telekom|vodafone|\\bo2\\b|telefonica|1&1|strato|ionos|congstar)', 80),
    ('Gesundheit & Sport',      'COUNTERPARTY_NAME', 'REGEX', '(wellpass|urban sports|fitness|mcfit|apotheke)', 80),
    ('Sonstige Einnahmen',      'COUNTERPARTY_NAME', 'REGEX', '(payback)', 80),
    ('Shopping',                'COUNTERPARTY_NAME', 'REGEX', '(amazon|\\botto\\b|zalando|ikea|mediamarkt|saturn|kleinanzeigen|tedi|rossmann|douglas|dm-drogerie)', 90),
    ('Shopping',                'PURPOSE', 'REGEX', 'ihr einkauf bei', 95);

INSERT INTO category_rule (category_id, field, match_type, pattern, priority, created_at)
SELECT c.id, d.field, d.match_type, d.pattern, d.priority, NOW()
FROM default_rule d
JOIN category c ON c.name = d.category_name;

DROP TABLE default_rule;
