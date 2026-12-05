package de.schwabe.finanzminister.forecast;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Expected development of the total balance of all accounts that have a balance set.
 *
 * @param available        {@code false} as long as no account has a balance set; all amounts are zero then
 * @param today            start of the forecast
 * @param until            last day of the forecast
 * @param balance          current total balance
 * @param endOfMonth       expected balance at the end of the current month
 * @param endBalance       expected balance on the last day of the forecast
 * @param lowest           lowest expected balance within the forecast, including today
 * @param variableMonthly  estimated variable spending per month (not covered by contracts), as a positive amount
 * @param incomeMonthly    expected recurring income per month
 * @param fixedCostsMonthly expected contract costs per month, as a positive amount
 * @param points           expected balance for every day from today until {@code until}
 * @param monthEnds        expected balance at each month end within the forecast
 * @param entries          expected recurring payments, sorted by date
 */
public record Forecast(boolean available, LocalDate today, LocalDate until, BigDecimal balance,
        BigDecimal endOfMonth, BigDecimal endBalance, ForecastPoint lowest, BigDecimal variableMonthly,
        BigDecimal incomeMonthly, BigDecimal fixedCostsMonthly, List<ForecastPoint> points,
        List<ForecastPoint> monthEnds, List<ForecastEntry> entries) {
}
