# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Finanzminister is a local personal finance manager (a Finanzguru clone): import bank CSV exports, categorize transactions, detect contracts, track budgets and savings goals, forecast balances, and track a securities portfolio and net worth. Quarkus backend (Java 21) with an Angular frontend in `src/main/webui`, served through Quarkus Quinoa.

## Commands

```bash
./mvnw quarkus:dev                          # backend + Angular dev server; app on :8080, API under /api, Swagger at /q/swagger-ui
DB_KIND=mysql ./mvnw quarkus:dev            # same against MySQL
./mvnw test                                 # backend tests (Dev Services start the DB in Docker)
./mvnw test -Dtest=SparkasseCsvParserTest   # single test class (append #method for one method)
DB_KIND=mysql ./mvnw test                   # backend tests against MySQL
./mvnw package                              # production build -> target/quarkus-app/quarkus-run.jar
cd src/main/webui && npm test               # frontend tests (Vitest); regenerates the API client first
cd src/main/webui && npm run generate:api   # regenerate the Angular API client from openapi.json
cd src/main/webui && npx prettier --check src   # frontend formatting (.prettierrc)
```

`./mvnw test` also writes a merged JaCoCo report (unit tests + `@QuarkusTest`) to `target/jacoco-report/` (`jacoco.xml`, `index.html`); the Qodana workflow feeds `jacoco.xml` to Qodana via `.qodana/code-coverage`.

Without Docker, point tests at an existing database:
`QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/finanzminister_test QUARKUS_DATASOURCE_USERNAME=postgres QUARKUS_DATASOURCE_PASSWORD=postgres ./mvnw test`.
For MySQL use a `jdbc:mysql://...` URL plus `DB_KIND=mysql`; with a local MySQL older than 8.4 also set `QUARKUS_DATASOURCE_DB_VERSION`. Backend tests share one database and do not clean up, so use a fresh database per run.

`DB_KIND` (`postgresql` default, or `mysql`) is a **build-time** property: it must be set for `package`, `quarkus:dev` and `test`, and each built JAR/image only works with one database. CI (`.github/workflows/`) builds and tests both variants.

## Java style (mandatory)

- No `var`; always explicit types.
- Always access fields and methods with `this.`.
- Monadic style: `Optional` instead of `null` in getters and return values; `map`/`flatMap`/`filter`/`orElse` instead of `if (x != null)`.
- Entities have private fields and getters; data access through a `PanacheRepository`, not Active Record.
- Constructor injection with `final` fields; parameters and locals are `final` too.
- Comments and Javadoc in English.

## Architecture

Packages are organized by domain under `de.schwabe.finanzminister`: `account`, `booking`, `importer`, `category`, `rule`, `refund`, `contract`, `budget`, `savings`, `dashboard`, `forecast`, `portfolio`, `mcp`, `user`, `common`. Each typically has an entity, a `*Repository`, a `*Service`, a JAX-RS `*Resource` (all under `/api`, see `quarkus.rest.path`) and record DTOs/requests.

**Import pipeline** (`importer.ImportService`), the core flow:
1. The account's `BankFormat` selects a `BookingParser` CDI bean (`SparkasseCsvParser`, `TradeRepublicCsvParser`, `VrBankCsvParser`). A new bank format = new `BankFormat` value + new `BookingParser` bean + anonymized fixture in `src/test/resources/import`.
2. Pending bookings in the imported date range are deleted, so booked versions replace them.
3. Each booking gets a `Fingerprint` (bank ID, otherwise SHA-256 of its data plus an occurrence counter); already-known fingerprints are skipped, which makes re-imports idempotent.
4. `rule.CategorizationService` assigns categories: transfers between own accounts (matched by account IBAN) always go to the transfer category, otherwise the first matching `CategoryRule` by priority wins. Bookings with `categoryManual = true` are never recategorized. Changing a category in the UI can create a rule and recategorize similar bookings.
5. `contract.ContractDetectionService` rescans recurring payments to detect contracts.

**Portfolio and forecast**: `portfolio` derives holdings from the securities trade columns of Trade Republic bookings (ISIN, quantity, unit price; a re-import refreshes them). A holding is valued at the newest of the last execution price, a fetched market price and a user-entered `SecurityPrice` (see Security prices). Net worth = month-end account balances (`AccountRepository.balanceAt`, shared with dashboard and forecast) + portfolio value. `forecast` projects the balance from today's balances, active contracts, recurring income and recent variable spending, ignoring transfers. Accounts flagged `excludedFromNetWorth` (e.g. loans, `AccountRepository.listIncludedInNetWorth`) are left out of net worth, the dashboard balance history and the forecast; in the forecast their bookings are ignored and transfers to them count as spending.

Dashboard, budget and contract queries and the income/expense totals of the booking list exclude `CategoryKind.TRANSFER` so transfers between own accounts are not counted as income/expense (the booking list only includes them when filtered by an explicit category). Creating or deleting an account and every startup (`rule.RecategorizeOnStartup`) recategorize all non-manual bookings, so new own IBANs and new default rules reach existing bookings.

**Security prices** (`portfolio.price`): `PriceRefreshService` fetches closing prices daily (`@Scheduled`, `finanzminister.prices.refresh-cron`) and on demand with each user's own API key (`PriceProviderSetting`, never returned or logged). Providers implement `PriceProvider` (a new provider = new `PriceProviderType` value + bean); `EodhdPriceProvider` resolves ISINs to euro listings (Xetra first), cached in `security_symbol`. Fetched prices are `security_price` rows with source `MARKET`; the user's `MANUAL` price of the same day wins. Tests use `testsupport.EodhdStub` (local HTTP server), never the real API.
**Refund links** (`refund`): a `RefundLink` groups expenses paid in advance with the refunds that paid them back (n:m); transfers cannot be linked. `RefundNetting` stores the offset part of each booking in `booking.netted_amount`, so every income/expense, dashboard, budget and forecast query sums `b.amount - b.nettedAmount`; `RefundService.recalculate` runs after imports and account deletion. `RefundMatcher` suggests exact amount matches for the UI.

**Users and security**: HTTP Basic via `quarkus-security-jpa` against `user.User` (table `app_user`, bcrypt, roles `admin`/`user`); all paths except `/q/health` need a login. `common.SameOriginFilter` rejects cross-site changing requests (CSRF protection, since browsers resend Basic credentials). Accounts, contracts, budgets, savings goals and user rules have a `user_id`; bookings belong to a user through their account. Every query must be restricted to `user.CurrentUser` (repositories have `...AndUser`/`listByUser` methods); categories and default rules (`user_id` null) are shared. Migration V7 creates `admin` without a password; `AdminBootstrap` sets it at startup from `finanzminister.admin.password` or logs a random one. Tests use `@TestSecurity(user = "admin", roles = "admin")`; `UserResourceTest` covers real Basic logins and data isolation. Calculation tests (`BookingTotalsTest`, `DashboardCalculationTest`, `BudgetCalculationTest`) instead log in as a fresh user per test (`testsupport.TestUser`) and build their bookings inline (`testsupport.SparkasseCsv`), so totals are exact although the tests share one database.

**MCP server** (`mcp`): quarkiverse `quarkus-mcp-server-http` serves tools for Claude Desktop/Code at `/mcp` (same Basic login, `CurrentUser` resolves inside tool calls). Tool classes are thin wrappers around the existing services; return records with `structuredContent = true` (lists wrapped in a record, since the structured root must be an object) and annotate classes with `@McpToolErrors`, which turns `ApplicationException`s into tool errors with their English message. Parse dates/months/id lists with `McpArguments`. `McpGuard` rejects cross-site requests (`Sec-Fetch-Site`/`Origin`) and answers 404 when `finanzminister.mcp.enabled=false`. Tools that change data never create rules implicitly; `createRule` is a separate tool. Tests call tools via `testsupport.McpCalls` as a fresh `TestUser`.

**Errors**: throw an `ApplicationException` subclass (`ResourceNotFoundException`, `ConflictException`, `BadRequestMessageException`, `ForbiddenActionException`, `ImportException`) with an `ErrorCode`. The code carries the English message with `{placeholder}` params; `ExceptionMappers` turns it into an `ErrorDto`, and the frontend translates by code.

**Database**: Flyway runs at startup, Hibernate only validates the schema. Schema changes only via a new migration, always for both databases with the same version number in `src/main/resources/db/migration/postgresql` and `.../mysql` (folder chosen via `quarkus.datasource.db-kind`). Never edit an applied migration, not even comments, since Flyway checksums would break existing databases (V1–V5 keep their German comments for this reason). MySQL migrations: double backslashes in strings, foreign keys as `CONSTRAINT ... FOREIGN KEY` instead of inline `REFERENCES`, tables with `COLLATE = utf8mb4_0900_as_cs`. HQL/JPQL stays database-neutral; no native queries. Default categories and rules are seeded in `V2`/`V3`.

**Frontend** (`src/main/webui/src/app`): standalone Angular components under `pages/`, app-wide state (logged-in user, app info) in `core/session.ts`, ECharts wrappers in `shared/`. Quinoa does not build the frontend in tests (`%test.quarkus.quinoa=false`). Many existing webui files are not Prettier-clean, so check only the files you change and never run `prettier --write src` in a feature PR.

**API client (generated, never edit)**: `src/main/webui/src/app/api/` is generated by ng-openapi-gen (`ng-openapi-gen.json`) from the committed spec `src/main/webui/openapi.json` and is gitignored. npm regenerates it on `install`, `start`, `build` and `test`, so Quinoa, Docker and CI builds need no running backend. Use the generated `*Service` classes from `api/services` and the types from `api/models` (one service per `@Tag`, one method per operation id = Java method name, which must be unique; `OpenApiSpecTest` checks this). After changing a resource or DTO run `./mvnw test -Dtest=OpenApiSpecTest`: it fails once and rewrites `openapi.json`, which you commit with the change. For accurate TypeScript types: response properties are all required (`ResponsePropertiesRequiredFilter`), mark DTO record components that can be `null` with `org.jetbrains.annotations.Nullable`, return typed values (`RestResponse<T>` instead of `Response`, `void` for 204), and document a `201` with `@APIResponse` including the schema.

## i18n

- English is the default, German is additional. The UI picks the language from localStorage (`finanzminister.language`), otherwise from the browser language; switching reloads the page so `LOCALE_ID` matches.
- New UI texts only via `src/main/webui/src/app/i18n/messages.en.ts` and `messages.de.ts` (same keys, enforced by the compiler), used in templates with `| t`.
- Backend errors are English: new errors as an `ErrorCode` with English text; the German translation lives under `error.<CODE>` in the frontend messages.
- Default categories have a `code` and are translated with `| categoryName: code`; new default categories need a code and entries under `category.<CODE>`.

## Commits and releases

Commits on `main` follow Conventional Commits (`feat(importer): ...`, `fix(budget): ...`, `!` for breaking); for squash merges the PR title must follow the format too. Release Please derives versions and `CHANGELOG.md` from them; a scheduled workflow merges the release PR monthly. Details in `CONTRIBUTING.md`.

## Deployment

CI publishes multi-arch images to `ghcr.io/kolka213/finanzminister` (`latest`, `X.Y.Z`; `-mysql` suffix for MySQL builds). `scripts/upgrade.sh` upgrades a `docker run` app container with a database backup and automatic rollback; see the README.

## Data

Never commit real bank statements. Test data must be anonymized.
