# Batch 0.10 – Theme Catalog Coordination

## Implemented
- `ThemeCatalogRepository` stages `.sttheme` packages through `ThemePackageImporter` before installation.
- The installation engine publishes the validated directory; Room registration follows in a database transaction.
- If Room registration fails, the newly published directory is removed.
- Activation delegates to the DAO's transactional single-active-theme operation.
- Rename and favorite changes validate that the catalog record exists.
- Inactive-theme deletion first moves the directory into a quarantine name, removes the catalog row transactionally, then removes quarantine. If the database step fails, the directory is moved back.
- Canonical-path checks prevent deletion outside the app themes directory.

## Boundaries and remaining work
- No UI is added in this checkpoint.
- Replacement of an existing theme is intentionally not exposed by the repository yet; safe replacement requires coordinated preservation of the old directory and catalog row.
- Filesystem and SQLite cannot share one atomic transaction. The quarantine/compensation approach reduces inconsistency but crash-recovery reconciliation is still required.
- Add instrumentation tests for process death between filesystem and database steps, and execute Room migration tests on Android.
- Full Gradle build and Android runtime tests have not been run in this environment.
