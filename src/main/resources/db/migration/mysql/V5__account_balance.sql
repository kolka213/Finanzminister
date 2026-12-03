-- Account balance on a reference date. The balance history is calculated backwards from the bookings.
ALTER TABLE account ADD COLUMN balance DECIMAL(15, 2);
ALTER TABLE account ADD COLUMN balance_date DATE;
