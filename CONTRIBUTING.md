# Contributing

## Commit messages (Conventional Commits)

Commits on `main` follow [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/).
[Release Please](https://github.com/googleapis/release-please) uses them to compute the next version and write `CHANGELOG.md`.

```
<type>[(scope)][!]: <short description>
```

| Type | When | Version |
| --- | --- | --- |
| `feat` | new feature | minor (1.**2**.0) |
| `fix` | bug fix | patch (1.1.**1**) |
| `perf` | performance | patch |
| `feat!`, `fix!` or footer `BREAKING CHANGE:` | incompatible change | major (**2**.0.0) |
| `docs`, `refactor`, `test`, `build`, `ci`, `chore` | everything else | no version of its own |

Examples:

```
feat(importer): add ING CSV format
fix(budget): count transfers between own accounts only once
feat(api)!: rename /api/bookings to /api/transactions
```

For pull requests merged with "Squash and merge", the PR title counts, so it must follow this format as well.

## Releases

- **Release PR:** After every push to `main`, Release Please keeps a PR "chore(main): release X.Y.Z" open. It bumps the version in `pom.xml` and extends `CHANGELOG.md`.
- **Release:** Once this PR is merged, the tag `vX.Y.Z` and a GitHub release are created, with one runnable JAR each for PostgreSQL and MySQL (`java -jar finanzminister-X.Y.Z-postgresql.jar`), plus the Docker images `ghcr.io/kolka213/finanzminister:X.Y.Z` and `:X.Y.Z-mysql`.
- **Docker `latest`:** Every push to `main` builds and tests the app and pushes `latest` (PostgreSQL) and `latest-mysql` to ghcr.io.
- **Schedule:** The `Scheduled release` workflow tests the open release PR against both databases on the first Monday of each month at 06:00 UTC and merges it if the tests pass. The `cron` line in `.github/workflows/scheduled-release.yml` controls the schedule.
- **Release now:** Merge the release PR manually, or start *Actions → Scheduled release → Run workflow*.
- **Force a version:** An empty commit (`git commit --allow-empty`) on `main` with the footer `Release-As: 2.0.0` sets the next version.
