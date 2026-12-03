package de.finanzminister.importer;

import de.finanzminister.common.ErrorCode;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Kleiner CSV-Leser für Bankexporte: Trennzeichen frei wählbar, Felder in Anführungszeichen,
 * verdoppelte Anführungszeichen als Escape. Zeilenumbrüche innerhalb von Feldern werden unterstützt.
 */
public final class CsvReader {

    private static final char QUOTE = '"';
    private static final char BOM = '﻿';

    private final char separator;
    private final Charset charset;

    public CsvReader(final char separator, final Charset charset) {
        this.separator = separator;
        this.charset = charset;
    }

    /**
     * Liest die Datei und liefert jede Datenzeile als Map von Spaltenname auf Wert.
     */
    public List<Row> read(final InputStream input) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, this.charset))) {
            final List<List<String>> records = this.parseRecords(reader);
            if (records.isEmpty()) {
                throw new ImportException(ErrorCode.IMPORT_EMPTY_FILE);
            }
            final List<String> header = records.get(0).stream()
                    .map(String::strip)
                    .map(name -> name.isEmpty() || name.charAt(0) != BOM ? name : name.substring(1))
                    .toList();
            return records.subList(1, records.size()).stream()
                    .filter(fields -> fields.stream().anyMatch(field -> !field.isBlank()))
                    .map(fields -> new Row(this.toMap(header, fields)))
                    .toList();
        } catch (final IOException e) {
            throw new ImportException(ErrorCode.IMPORT_UNREADABLE_FILE, Map.of(), e);
        }
    }

    private Map<String, String> toMap(final List<String> header, final List<String> fields) {
        return IntStream.range(0, Math.min(header.size(), fields.size()))
                .boxed()
                .collect(Collectors.toMap(header::get, fields::get, (first, second) -> first, HashMap::new));
    }

    private List<List<String>> parseRecords(final BufferedReader reader) throws IOException {
        final List<List<String>> records = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        final StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        int next = reader.read();
        while (next != -1) {
            final char current = (char) next;
            next = reader.read();
            if (inQuotes) {
                if (current == QUOTE && next == QUOTE) {
                    field.append(QUOTE);
                    next = reader.read();
                } else if (current == QUOTE) {
                    inQuotes = false;
                } else {
                    field.append(current);
                }
            } else if (current == QUOTE) {
                inQuotes = true;
            } else if (current == this.separator) {
                fields.add(field.toString());
                field.setLength(0);
            } else if (current == '\n') {
                fields.add(field.toString());
                field.setLength(0);
                records.add(fields);
                fields = new ArrayList<>();
            } else if (current != '\r') {
                field.append(current);
            }
        }
        if (field.length() > 0 || !fields.isEmpty()) {
            fields.add(field.toString());
            records.add(fields);
        }
        return records;
    }

    /**
     * Eine Datenzeile. Leere Felder werden als leeres {@link Optional} geliefert.
     */
    public record Row(Map<String, String> values) {

        public Optional<String> get(final String column) {
            return Optional.ofNullable(this.values.get(column))
                    .map(String::strip)
                    .filter(value -> !value.isEmpty());
        }

        public String require(final String column) {
            return this.get(column)
                    .orElseThrow(() -> new ImportException(ErrorCode.IMPORT_MISSING_COLUMN, Map.of("column", column)));
        }

        public boolean hasColumn(final String column) {
            return this.values.containsKey(column);
        }
    }
}
