package de.finanzminister.importer;

import de.finanzminister.account.BankFormat;
import java.io.InputStream;
import java.util.List;

/**
 * Liest die Exportdatei einer Bank in ein einheitliches Format.
 */
public interface BookingParser {

    BankFormat format();

    List<ParsedBooking> parse(InputStream input);
}
