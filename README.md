# Finanzminister

Lokale Finanzverwaltung im Stil von Finanzguru: Umsätze importieren, kategorisieren, Verträge erkennen, Budgets und Auswertungen.

## Techstack

- **Backend:** Quarkus 4 (Java 21), Quarkus REST mit Jackson, Hibernate ORM mit Panache, Flyway, PostgreSQL oder MySQL
- **Frontend:** Angular 22 in `src/main/webui`, eingebunden über [Quarkus Quinoa](https://docs.quarkiverse.io/quarkus-quinoa/dev/)

## Starten

Voraussetzungen: Java 21, Node.js 22 und Docker.

```bash
./mvnw quarkus:dev
```

Quarkus startet PostgreSQL automatisch per Docker (Dev Services) und den Angular-Dev-Server gleich mit.
Die App läuft dann unter http://localhost:8080, die API unter http://localhost:8080/api und die API-Doku unter http://localhost:8080/q/swagger-ui.

### Produktivbetrieb

```bash
cp .env.example .env   # eigenes Passwort bei DB_PASSWORD eintragen
docker compose up -d
./mvnw package
java -jar target/quarkus-app/quarkus-run.jar
```

Docker Compose und Quarkus lesen `DB_USER` und `DB_PASSWORD` aus der `.env`. Die Datenbankadresse lässt sich über `DB_URL` ändern.
Die `.env` ist in `.gitignore` eingetragen und wird nicht eingecheckt.

### MySQL statt PostgreSQL

Unterstützt werden PostgreSQL (Standard) und MySQL ab 8.4. Die Datenbankart steht beim Bauen fest, deshalb muss `DB_KIND` schon für `./mvnw package` bzw. `./mvnw quarkus:dev` gesetzt sein:

```bash
DB_KIND=mysql ./mvnw quarkus:dev   # Dev Services starten MySQL per Docker
```

Für den Produktivbetrieb `DB_KIND=mysql` in die `.env` eintragen, dann `docker compose up -d mysql`, `./mvnw package` und die App wie oben starten.
Ohne `DB_URL` verbindet sich die App mit `localhost:3306/finanzminister`.
Ein Umzug bestehender Daten zwischen PostgreSQL und MySQL ist nicht vorgesehen.

## Umsätze importieren

1. Unter **Konten** ein Konto anlegen und das passende Importformat wählen. Die IBAN angeben, damit Überweisungen zwischen eigenen Konten als Umbuchung erkannt werden.
2. Exportdatei der Bank über **CSV importieren** hochladen:
   - **Sparkasse / Ospa:** Online-Banking → Umsätze → Export „Excel (CSV-CAMT V2)“
   - **Trade Republic:** Transaktionsexport als CSV
3. Mehrfaches Importieren derselben Datei ist unproblematisch, Duplikate werden erkannt. Vorgemerkte Umsätze werden beim nächsten Import durch die gebuchten ersetzt.

Umsätze werden über Regeln automatisch kategorisiert (Standardregeln in `db/migration/<datenbank>/V3__default_rules.sql`). Wer in der Umsatzliste eine Kategorie ändert, legt damit eine eigene Regel an, die auch alle ähnlichen Umsätze umsortiert.

## Tests

```bash
./mvnw test                      # Backend (braucht Docker für PostgreSQL)
cd src/main/webui && npx ng test # Frontend
```

Ohne Docker kann eine lokale PostgreSQL-Datenbank genutzt werden:

```bash
QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/finanzminister_test \
QUARKUS_DATASOURCE_USERNAME=postgres QUARKUS_DATASOURCE_PASSWORD=postgres ./mvnw test
```

Gegen MySQL testen:

```bash
DB_KIND=mysql ./mvnw test        # mit Docker (Dev Services)
DB_KIND=mysql QUARKUS_DATASOURCE_JDBC_URL=jdbc:mysql://localhost:3306/finanzminister_test \
QUARKUS_DATASOURCE_USERNAME=root QUARKUS_DATASOURCE_PASSWORD=root ./mvnw test
```

## Releases

Versionen und `CHANGELOG.md` entstehen automatisch aus Conventional Commits, Releases erscheinen monatlich mit fertigen JARs unter [Releases](../../releases). Details in [CONTRIBUTING.md](CONTRIBUTING.md).

### Docker-Image

Fertige Images liegen in der GitHub Container Registry unter `ghcr.io/kolka213/finanzminister`:

| Tag | Inhalt |
| --- | --- |
| `latest` / `latest-mysql` | aktueller Stand von `main`, nach jedem Push neu gebaut |
| `X.Y.Z` / `X.Y.Z-mysql` | Release `vX.Y.Z` |

Tags ohne Endung sind für PostgreSQL gebaut, `-mysql` für MySQL, weil die Datenbankart beim Bauen feststeht.

```bash
docker run -p 8080:8080 \
  -e DB_URL=jdbc:postgresql://<host>:5432/finanzminister \
  -e DB_USER=finanzminister -e DB_PASSWORD=<passwort> \
  ghcr.io/kolka213/finanzminister:latest
```

Läuft die Datenbank aus `docker-compose.yml` auf demselben Rechner, ist `<host>` unter Linux mit `--network host` einfach `localhost`, sonst `host.docker.internal`.

## Datenschutz

Echte Kontoauszüge gehören **nicht** ins Repository. Testdaten unter `src/test/resources` sind anonymisiert.
