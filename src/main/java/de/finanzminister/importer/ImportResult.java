package de.finanzminister.importer;

/**
 * Ergebnis eines Dateiimports.
 *
 * @param total           Umsätze in der Datei
 * @param imported        neu gespeicherte Umsätze
 * @param duplicates      übersprungene, bereits vorhandene Umsätze
 * @param pendingReplaced ersetzte vorgemerkte Umsätze aus früheren Importen
 * @param uncategorized   neue Umsätze ohne Kategorie
 */
public record ImportResult(int total, int imported, int duplicates, int pendingReplaced, int uncategorized) {
}
