# Mitarbeit

## Commit-Nachrichten (Conventional Commits)

Commits auf `main` folgen [Conventional Commits](https://www.conventionalcommits.org/de/v1.0.0/).
Daraus berechnet [Release Please](https://github.com/googleapis/release-please) die nächste Version und schreibt das `CHANGELOG.md`.

```
<typ>[(bereich)][!]: <kurze Beschreibung>
```

| Typ | Wann | Version |
| --- | --- | --- |
| `feat` | neue Funktion | Minor (1.**2**.0) |
| `fix` | Fehlerbehebung | Patch (1.1.**1**) |
| `perf` | Performance | Patch |
| `feat!`, `fix!` oder Fußzeile `BREAKING CHANGE:` | inkompatible Änderung | Major (**2**.0.0) |
| `docs`, `refactor`, `test`, `build`, `ci`, `chore` | alles andere | keine eigene Version |

Beispiele:

```
feat(importer): add ING CSV format
fix(budget): count transfers between own accounts only once
feat(api)!: rename /api/bookings to /api/transactions
```

Bei Pull Requests mit „Squash and merge“ zählt der PR-Titel, er muss dann ebenfalls diesem Format folgen.

## Releases

- **Release-PR:** Nach jedem Push auf `main` hält Release Please einen PR „chore(main): release X.Y.Z“ offen. Er hebt die Version in der `pom.xml` an und ergänzt das `CHANGELOG.md`.
- **Release:** Sobald dieser PR gemergt ist, entstehen der Tag `vX.Y.Z` und ein GitHub Release mit je einem lauffähigen JAR für PostgreSQL und MySQL (`java -jar finanzminister-X.Y.Z-postgresql.jar`) sowie die Docker-Images `ghcr.io/kolka213/finanzminister:X.Y.Z` und `:X.Y.Z-mysql`.
- **Docker `latest`:** Jeder Push auf `main` baut und testet die App und schiebt `latest` (PostgreSQL) und `latest-mysql` nach ghcr.io.
- **Zeitplan:** Der Workflow `Scheduled release` testet den offenen Release-PR am ersten Montag im Monat um 06:00 UTC gegen beide Datenbanken und mergt ihn, wenn die Tests grün sind. Den Rhythmus ändert die `cron`-Zeile in `.github/workflows/scheduled-release.yml`.
- **Sofort releasen:** Den Release-PR von Hand mergen oder unter *Actions → Scheduled release → Run workflow* starten.
- **Version erzwingen:** Ein leerer Commit (`git commit --allow-empty`) mit der Fußzeile `Release-As: 2.0.0` auf `main` setzt die nächste Version fest.
