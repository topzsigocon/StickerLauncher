# ADR-016: Initial Android build toolchain

Status: Proposed pinned baseline — pending Gradle sync and device validation.

- AGP 9.4.1
- Kotlin 2.5.0
- Gradle 9.6.0
- JDK 17
- compileSdk 37 / targetSdk 37 / minSdk 29
- Compose UI/Foundation 1.13.1
- Material 3 1.5.0

Rationale: select a mutually compatible stable toolchain rather than independently selecting each newest version. Revisit after initial build and Android Studio compatibility check.
