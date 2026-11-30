# Finanzminister

Lokale Finanzverwaltung im Stil von Finanzguru: Umsätze importieren, kategorisieren, Verträge erkennen, Budgets und Auswertungen.

## Techstack

- **Backend:** Quarkus 4 (Java 21), Quarkus REST mit Jackson, Hibernate ORM mit Panache, Flyway, PostgreSQL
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

## Datenschutz

Echte Kontoauszüge gehören **nicht** ins Repository. Testdaten unter `src/test/resources` sind anonymisiert.
