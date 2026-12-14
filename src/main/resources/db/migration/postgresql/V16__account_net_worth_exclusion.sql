-- Accounts such as loans can be left out of net worth, the balance history and the forecast.
ALTER TABLE account ADD COLUMN excluded_from_net_worth BOOLEAN NOT NULL DEFAULT FALSE;
