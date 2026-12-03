# Finanzminister

Lokale Finanzverwaltung (Finanzguru-Klon) mit Quarkus-Backend und Angular-Frontend (`src/main/webui`, via Quinoa).

## Java-Stil (verbindlich)

- Kein `var`, immer explizite Typen.
- Klassenfelder und -methoden immer mit `this.` ansprechen.
- Monadischer Stil: `Optional` statt `null` in Gettern und Rückgabewerten, `map`/`flatMap`/`filter`/`orElse` statt `if (x != null)`.
- Entities mit privaten Feldern und Gettern, Zugriff über `PanacheRepository`, nicht Active Record.
- Konstruktorinjektion, Felder `final`.

## Struktur

Pakete nach Fachlichkeit unter `de.finanzminister`: `account`, `booking`, `importer`, `category`, `rule`, `contract`, `budget`, `common`.
Schemaänderungen nur per neuer Flyway-Migration in `src/main/resources/db/migration`.

## Daten

Keine echten Kontoauszüge committen. Testdaten anonymisieren.
