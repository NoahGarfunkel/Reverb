# Reverb coding instructions

- The Reverb backend is organized into API, Business, and Data layers: Business owns framework-independent domain and application contracts; Data implements persistence and provider adapters; API owns HTTP behavior and composition-root wiring. API's `Program.cs` may reference Data for dependency injection. Add projects or choose separate deployment boundaries when concrete requirements justify them.
- Prefer API endpoints that depend on Business contracts, with Data implementations behind them. Auth Identity/API coupling is an intentional exception for now; do not add abstractions or projects solely for consistency.
- For EF Core schema changes, do not add incremental migrations. Update or recreate the existing base migration instead.
- In Reverb Data, keep EF Core entity mappings in dedicated `IEntityTypeConfiguration<TEntity>` classes under `Configurations` and apply them in `ReverbDbContext`, following `PostConfiguration`.
- For Android and Kotlin, follow official Android and Kotlin guidance. Consider future Kotlin Multiplatform compatibility, but do not implement multiplatform support yet.
- Before adding JVM/Android-only APIs or dependencies, check the project's Kotlin version and available common multiplatform APIs. Prefer a suitable stable common API; otherwise explain and isolate the platform-specific choice.
- When adding or updating dependencies or tooling, use the latest compatible stable versions and verify compatibility rather than assuming it.
- Prefer clear names and control flow over comments when code can express the intent. Name new files for their responsibility, and reconsider existing filenames when substantial changes alter their role. Review new and changed variable and function names for clarity and consistency with nearby code; distinguish one-shot retrieval from observation. Use comments to explain non-obvious rationale or invariants.
- Before finalizing code changes, review spacing and blank-line grouping against nearby code; keep related statements together and separate distinct logical steps.
- Do not add compatibility or migration paths solely to preserve pre-deployment persisted development data, including auth/session preferences; it can be reset. Do not reset user data without explicit authorization.
- Do not introduce placeholder UI text or behavior without user agreement. Keep user-facing errors nontechnical and consistent.

## Testing

- Use isolated unit tests; defer integration tests.
- Organize tests around the class, service, or other unit under test. Focus on important behavior with clear, independent tests rather than trivial cases.
- Create API, Data, or Business unit-test projects when there is actual work for them; do not create empty projects.
- When choosing testing tools or citing documented patterns, consult current official documentation and representative real-world usage; distinguish recommendations from examples and Reverb-specific choices. When modern tooling is requested, assess the whole stack, including the runner, versions, compatibility, and current alternatives.
- For Kotlin tests, prefer `kotlin.test` annotations and assertions where practical for future multiplatform compatibility; platform-specific runners, extensions, and mocks are appropriate when needed.

## Build verification

- Backend: From the repository root, run `dotnet build backend\backend.slnx` with the .NET 11 SDK.
- Android: From `android`, run `.\gradlew.bat :app:assembleDebug` with a JDK available via `JAVA_HOME` or `PATH` and the Android SDK configured. This was verified with Android Studio's JDK 25.
