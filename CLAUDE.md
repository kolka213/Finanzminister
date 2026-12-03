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

## Sprache (i18n)

- Englisch ist Standard, Deutsch zusätzlich. Die Oberfläche wählt die Sprache aus localStorage (`finanzminister.language`), sonst aus der Browsersprache; Umschalten lädt die Seite neu, damit `LOCALE_ID` passt.
- Neue UI-Texte nur über `src/main/webui/src/app/i18n/messages.en.ts` und `messages.de.ts` (gleiche Schlüssel, prüft der Compiler), im Template per `| t`.
- Backend-Fehler auf Englisch: neue Fehler als `ErrorCode` mit englischem Text, geworfen über eine `ApplicationException`-Unterklasse; die deutsche Übersetzung steht unter `error.<CODE>` im Frontend.
- Standardkategorien haben einen `code` und werden per `| categoryName: code` übersetzt; neue Standardkategorien brauchen einen Code und Einträge unter `category.<CODE>`.
