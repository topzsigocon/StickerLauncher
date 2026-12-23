# Batch 0.10 – Theme Lifecycle QA Matrix

This checkpoint adds focused automated test cases for the archive policy and records the remaining end-to-end scenarios required before release verification.

## Automated unit-test coverage added

`ThemeArchivePolicyTest` covers:
- Acceptance of safe nested asset paths.
- Rejection of traversal, absolute, drive-letter, backslash, dot-segment, and empty-segment paths.
- Rejection of blank and overlong paths.
- Rejection of archives missing required package entries.
- Rejection of duplicate ZIP entry names.
- Rejection of unsafe archive entry paths before extraction.

Existing tests continue to cover writer output, checksum verification, tampered content rejection, staging, installation, and duplicate theme-ID rejection.

## Required integration/device test matrix (not yet executed)

| Scenario | Expected behavior | Status |
|---|---|---|
| Export then import a valid theme | Imported package passes checksum and manifest validation | Pending Android integration test |
| Cancel document picker | No theme or temporary file is created | Pending device test |
| Import duplicate theme ID | Existing theme remains unchanged; import is rejected with a clear message | Pending device test |
| Corrupt checksum | Package is rejected before installation | Covered at engine-test level; JUnit not run here |
| ZIP path traversal | Package is rejected; no file is written outside staging | Policy unit test added; JUnit not run here |
| Interrupted installation | Startup recovery restores a consistent catalog/directory state | Pending process-death test |
| Interrupted deletion | Quarantined theme can be recovered or safely finalized | Pending process-death test |
| Theme referenced by active world | Deletion is blocked or requires a safe reassignment flow | Pending repository/device test |
| Asset referenced by another theme | Shared data is not deleted with one theme | Pending integration test |
| Low storage / write failure | Operation fails safely and temporary data is cleaned | Pending device test |

## Verification boundary

The repository's Python source-integrity checks can validate source contracts, but they do not execute Kotlin/JUnit tests or Android framework behavior. This checkpoint must remain WIP until Gradle/JUnit, Room integration, document-picker, and process-death recovery tests are run on an Android-capable build environment.
