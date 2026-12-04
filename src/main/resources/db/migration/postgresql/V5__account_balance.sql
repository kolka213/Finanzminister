-- Kontostand zu einem Stichtag. Daraus wird der Verlauf über die Umsätze zurückgerechnet.
ALTER TABLE account ADD COLUMN balance NUMERIC(15, 2);
ALTER TABLE account ADD COLUMN balance_date DATE;
