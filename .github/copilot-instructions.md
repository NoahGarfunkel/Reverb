# Reverb coding instructions

- The Reverb backend is organized into API, Business, and Data layers: Business owns framework-independent domain and application contracts; Data implements persistence and provider adapters; API owns HTTP behavior and composition-root wiring. API's `Program.cs` may reference Data for dependency injection. Add projects or choose separate deployment boundaries when concrete requirements justify them.
- Prefer API endpoints that depend on Business contracts, with Data implementations behind them. Auth Identity/API coupling is an intentional exception for now; do not add abstractions or projects solely for consistency.
- For EF Core schema changes, do not add incremental migrations. Update or recreate the existing base migration instead.
- In Reverb Data, keep EF Core entity mappings in dedicated `IEntityTypeConfiguration<TEntity>` classes under `Configurations` and apply them in `ReverbDbContext`, following `PostConfiguration`.
- For Android and Kotlin, follow official Android and Kotlin guidance. Consider future Kotlin Multiplatform compatibility, but do not implement multiplatform support yet.
- Do not introduce placeholder UI text or behavior without user agreement. Keep user-facing errors nontechnical and consistent.
- Do not create or modify test files unless the user explicitly requests tests. Running existing tests or builds for validation is allowed.

## Build verification

- Backend: From the repository root, run `dotnet build backend\backend.slnx` with the .NET 11 SDK.
- Android: From `android`, run `.\gradlew.bat :app:assembleDebug` with a JDK available via `JAVA_HOME` or `PATH` and the Android SDK configured. This was verified with Android Studio's JDK 25.
