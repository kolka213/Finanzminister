package de.schwabe.finanzminister.importer;

/**
 * Result of a file import.
 *
 * @param total           bookings in the file
 * @param imported        newly stored bookings
 * @param duplicates      skipped bookings that already existed
 * @param pendingReplaced replaced pending bookings from earlier imports
 * @param uncategorized   new bookings without a category
 */
public record ImportResult(int total, int imported, int duplicates, int pendingReplaced, int uncategorized) {
}
