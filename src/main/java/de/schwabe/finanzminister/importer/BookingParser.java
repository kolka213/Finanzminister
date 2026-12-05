package de.schwabe.finanzminister.importer;

import de.schwabe.finanzminister.account.BankFormat;
import java.io.InputStream;
import java.util.List;

/**
 * Reads a bank's export file into a common format.
 */
public interface BookingParser {

    BankFormat format();

    List<ParsedBooking> parse(InputStream input);
}
