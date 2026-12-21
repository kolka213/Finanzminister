# Finanzminister

[![Release](https://img.shields.io/github/v/release/kolka213/Finanzminister)](https://github.com/kolka213/Finanzminister/releases/latest)
[![Container image](https://img.shields.io/github/actions/workflow/status/kolka213/Finanzminister/container.yml?branch=main&label=container%20image)](https://github.com/kolka213/Finanzminister/actions/workflows/container.yml)
[![Qodana](https://img.shields.io/github/actions/workflow/status/kolka213/Finanzminister/qodana_code_quality.yml?branch=main&label=qodana)](https://github.com/kolka213/Finanzminister/actions/workflows/qodana_code_quality.yml)
[![Release Please](https://img.shields.io/github/actions/workflow/status/kolka213/Finanzminister/release-please.yml?branch=main&label=release%20please)](https://github.com/kolka213/Finanzminister/actions/workflows/release-please.yml)
[![License](https://img.shields.io/github/license/kolka213/Finanzminister)](LICENSE)
[![ghcr.io](https://img.shields.io/badge/ghcr.io-finanzminister-2496ED?logo=docker&logoColor=white)](https://github.com/kolka213/Finanzminister/pkgs/container/finanzminister)
[![Conventional Commits](https://img.shields.io/badge/Conventional%20Commits-1.0.0-FE5196?logo=conventionalcommits&logoColor=white)](https://conventionalcommits.org)

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Quarkus 4](https://img.shields.io/badge/Quarkus-4-4695EB?logo=quarkus&logoColor=white)
![Angular 22](https://img.shields.io/badge/Angular-22-DD0031?logo=angular&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-4479A1?logo=mysql&logoColor=white)

Local personal finance manager in the style of Finanzguru: import transactions, categorize them, detect contracts, track budgets and analytics.

## Tech stack

- **Backend:** Quarkus 4 (Java 21), Quarkus REST with Jackson, Hibernate ORM with Panache, Flyway, PostgreSQL or MySQL
- **Frontend:** Angular 22 in `src/main/webui`, integrated via [Quarkus Quinoa](https://docs.quarkiverse.io/quarkus-quinoa/dev/)

## Getting started

Requirements: Java 21, Node.js 22 and Docker.

```bash
./mvnw quarkus:dev
```

Quarkus starts PostgreSQL automatically via Docker (Dev Services) and the Angular dev server along with it.
The app then runs at http://localhost:8080, the API at http://localhost:8080/api and the API docs at http://localhost:8080/q/swagger-ui.
In dev mode you sign in as `admin` with the password `admin`.

### Production

```bash
cp .env.example .env   # set your own password in DB_PASSWORD
docker compose up -d
./mvnw package
java -jar target/quarkus-app/quarkus-run.jar
```

Docker Compose and Quarkus read `DB_USER` and `DB_PASSWORD` from `.env`. The database address can be changed via `DB_URL`.
`.env` is listed in `.gitignore` and is not committed.

### Users and login

The app uses HTTP Basic authentication: the browser asks for username and password when you open it.
Each user only sees their own accounts, transactions, contracts and budgets. Categories and the default
categorization rules are shared.

On the first start the app has one user, `admin`. Its password is taken from `FINANZMINISTER_ADMIN_PASSWORD`
(e.g. in `.env`); without it a random password is generated and printed once in the log
(`Initial login: user 'admin', password '...'`). Data that existed before users were introduced belongs to `admin`.

Admins create further users on the **Profile** page (username, initial password, optionally admin rights),
can set new passwords and delete users together with all their data. Every user can change their own password there.
To sign out, close the browser.

HTTP Basic sends the password with every request, so outside your own machine only run the app behind HTTPS
(e.g. a reverse proxy) and publish its port only on `127.0.0.1` (see [Docker image](#docker-image)).
Behind a reverse proxy also set `QUARKUS_HTTP_PROXY_PROXY_ADDRESS_FORWARDING=true`, so the app sees the real client
addresses for the login lockout.

After too many wrong passwords from one address for one username, that address is locked out for that username and
gets `429 Too Many Requests` until the lock ends, even with the right password. Other addresses are not affected.

| Environment variable | Default | Meaning |
|---|---|---|
| `FINANZMINISTER_LOGIN_MAX_FAILURES` | `10` | Failed logins per address and username before the lockout |
| `FINANZMINISTER_LOGIN_LOCK_DURATION` | `15M` | How long failures are counted and the lockout lasts |

### MySQL instead of PostgreSQL

PostgreSQL (default) and MySQL 8.4+ are supported. The database kind is fixed at build time, so `DB_KIND` must already be set for `./mvnw package` or `./mvnw quarkus:dev`:

```bash
DB_KIND=mysql ./mvnw quarkus:dev   # Dev Services start MySQL via Docker
```

For production, add `DB_KIND=mysql` to `.env`, then run `docker compose up -d mysql`, `./mvnw package` and start the app as above.
Without `DB_URL` the app connects to `localhost:3306/finanzminister`.
Migrating existing data between PostgreSQL and MySQL is not supported.

## Importing transactions

1. Under **Accounts**, create an account and choose the matching import format. Enter the IBAN so that transfers between your own accounts are recognized as internal transfers.
2. Upload your bank's export file via **Import CSV**:
   - **Sparkasse / Ospa:** online banking → Umsätze → export "Excel (CSV-CAMT V2)"
   - **Trade Republic:** transaction export as CSV
   - **VR Bank / Volksbank Raiffeisenbank:** online banking → Umsätze → export as CSV
   - **Sparkasse credit card:** online banking → credit card → Umsätze → export as CSV. A credit card account needs no IBAN; the monthly settlement ("Einzug des Rechnungsbetrages") is categorized as a transfer on both sides, card payments by their merchant category code.
3. Importing the same file several times is safe, duplicates are detected. Pending transactions are replaced by the booked ones on the next import.

Transactions are categorized automatically by rules (default rules in `db/migration/<database>/V3__default_rules.sql`). Changing a category in the transaction list creates your own rule, which also re-sorts all similar transactions.

## Using Finanzminister from Claude

The app has a built-in [MCP](https://modelcontextprotocol.io) server at `/mcp`, so Claude Code or Claude Desktop on the same machine can search your transactions, categorize them, link refunds, create rules and answer questions about cash flow, budgets, contracts, savings goals, forecast, portfolio and net worth. It uses the same login as the web app and only sees the data of that user; use a user without admin rights for it, since the stored credentials also work for the whole REST API. Claude asks before it changes anything; `reviewMonth` is a ready-made prompt for a monthly review.

The login is sent as an HTTP Basic header: `Basic ` followed by the Base64 encoding of `user:password`, e.g. `echo -n 'pascal:secret' | base64`.

**Claude Code:**

```bash
claude mcp add --transport http finanzminister http://localhost:8080/mcp \
  --header "Authorization: Basic <base64 of user:password>"
```

**Claude Desktop** (Settings → Developer → Edit Config, `claude_desktop_config.json`; needs Node.js for `npx`):

```json
{
  "mcpServers": {
    "finanzminister": {
      "command": "npx",
      "args": ["mcp-remote", "http://localhost:8080/mcp", "--header", "Authorization:${AUTH_HEADER}"],
      "env": { "AUTH_HEADER": "Basic <base64 of user:password>" }
    }
  }
}
```

The endpoint only accepts requests without a browser origin or from the app itself, so web pages cannot call it. To switch it off, set `FINANZMINISTER_MCP_ENABLED=false`; `/mcp` then answers 404 and the rest of the app is unaffected.

## Security prices

The portfolio values holdings with the latest trade price, a price you enter, or a market price fetched with your own API key. Each user adds a provider and key under **Profile → Price data** (currently [EODHD](https://eodhd.com/financial-apis/), whose free plan allows 20 calls per day). Prices are fetched once a day at 23:00 and on demand with **Update prices** on the portfolio page; securities are found by ISIN on Xetra or another euro exchange.

| Environment variable | Default | Meaning |
|---|---|---|
| `FINANZMINISTER_PRICES_REFRESH_CRON` | `0 0 23 * * ?` | When prices are fetched; `off` disables the daily run |
| `FINANZMINISTER_PRICES_MAX_CALLS` | `20` | Provider calls per refresh and user; holdings left over follow next time |

The API key is stored in the database and never returned by the API or logged.

## Tests

```bash
./mvnw test                      # backend (needs Docker for PostgreSQL)
cd src/main/webui && npm test    # frontend
```

Without Docker, a local PostgreSQL database can be used:

```bash
QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/finanzminister_test \
QUARKUS_DATASOURCE_USERNAME=postgres QUARKUS_DATASOURCE_PASSWORD=postgres ./mvnw test
```

Testing against MySQL:

```bash
DB_KIND=mysql ./mvnw test        # with Docker (Dev Services)
DB_KIND=mysql QUARKUS_DATASOURCE_JDBC_URL=jdbc:mysql://localhost:3306/finanzminister_test \
QUARKUS_DATASOURCE_USERNAME=root QUARKUS_DATASOURCE_PASSWORD=root ./mvnw test
```

## Releases

Versions and `CHANGELOG.md` are generated automatically from Conventional Commits; releases are published monthly with ready-to-run JARs under [Releases](../../releases). Details in [CONTRIBUTING.md](CONTRIBUTING.md).

### Docker image

Prebuilt images are available in the GitHub Container Registry at `ghcr.io/kolka213/finanzminister`:

| Tag | Contents |
| --- | --- |
| `latest` / `latest-mysql` | current state of `main`, rebuilt on every push |
| `X.Y.Z` / `X.Y.Z-mysql` | release `vX.Y.Z` |

Tags without a suffix are built for PostgreSQL, `-mysql` for MySQL, because the database kind is fixed at build time.
All images are multi-arch (`linux/amd64` and `linux/arm64`, e.g. Apple Silicon or Raspberry Pi 4/5), Docker picks the right one automatically.

```bash
docker run -p 127.0.0.1:8080:8080 \
  -e DB_URL=jdbc:postgresql://<host>:5432/finanzminister \
  -e DB_USER=finanzminister -e DB_PASSWORD=<password> \
  ghcr.io/kolka213/finanzminister:latest
```

`127.0.0.1:` keeps the app reachable only from this machine; a reverse proxy with HTTPS on the same machine can
still forward to it. Use `-p 8080:8080` only in a network you trust, since the password travels unencrypted.

If the database from `docker-compose.yml` runs on the same machine, `<host>` is simply `localhost` on Linux with `--network host`, otherwise `host.docker.internal`.

#### Upgrading a container

If app and database run as separate containers started with `docker run`, `scripts/upgrade.sh` upgrades the app container in one step:

```bash
scripts/upgrade.sh                                # newest image (latest / latest-mysql)
scripts/upgrade.sh --tag 3.2.0                    # a specific release
scripts/upgrade.sh --app finanzminister --db finanzminister-db --tag 3.2.0
```

The script reads the current container's settings with `docker inspect` (environment, ports, networks, volumes, restart policy, extra hosts), pulls the new image, stops the app, backs up the database to `./backups` (`pg_dump` or `mysqldump` inside the database container), and starts a new container with the same settings.
It then waits for Flyway and `/q/health/ready`. If the new version does not come up, it removes the new container, restores the backup if the schema was already migrated, and starts the old container again.
App and database containers are detected automatically when there is only one of each; otherwise pass `--app` and `--db`. MySQL setups get the `-mysql` tag suffix automatically. `scripts/upgrade.sh --help` lists all options.

To restore a backup by hand, stop the app and run
`docker exec -i <db-container> psql -U finanzminister -d finanzminister < backups/<file>.sql` (into an empty database)
or `docker exec -i <db-container> mysql -u finanzminister -p finanzminister < backups/<file>.sql`.

## Privacy

Real bank statements do **not** belong in the repository. Test data under `src/test/resources` is anonymized.
