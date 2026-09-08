---
description: 'Android (Kotlin) architecture, coroutines, DI, data, testing, performance, and security best practices for a mid-level Android developer.'
applyTo: '**/*.kt,**/*.java'
---

# Android (Native) Best Practices

Context for the AI: assume Kotlin, Gradle Kotlin DSL, min API 24+, and a developer with several years of Android experience — skip beginner explanations, focus on architecture and correctness.

## Architecture
- Follow a layered architecture: UI → ViewModel → Domain (UseCase, optional) → Data (Repository → DataSource).
- One ViewModel per screen. Don't share a single ViewModel across unrelated screens just to avoid creating a new class.
- Repositories are the single source of truth. ViewModels never talk to DAOs or Retrofit services directly.
- Model UI state with a sealed interface/class (`sealed interface ScreenState { data object Loading : ScreenState; data class Success(...) : ScreenState; data class Error(...) : ScreenState }`) instead of several nullable/boolean fields.
- Enforce unidirectional data flow: events go up via lambdas/callbacks, state flows down via `StateFlow`.
- Keep ViewModels free of `Context`, `View`, and `Activity` references so they stay unit-testable.

## Kotlin & Coroutines
- Use structured concurrency: launch coroutines in `viewModelScope` or `lifecycleScope`. Never use `GlobalScope`.
- Prefer `Flow` / `StateFlow` / `SharedFlow` over `LiveData` for new code. Keep `LiveData` only at legacy View-observation boundaries.
- Do IO/blocking work with `withContext(Dispatchers.IO)` inside the repository/data layer, not inside the ViewModel.
- Avoid `!!`. Use `?:`, `requireNotNull`, sealed types, or early returns instead.
- Represent recoverable errors in the type system (`Result<T>` or a custom sealed `Outcome`) rather than letting exceptions cross layer boundaries.
- Use extension functions to keep call sites readable, but don't hide business logic inside them — a reader should be able to find where a rule lives.

## Dependency Injection
- Use Hilt unless the project already standardized on Koin. Don't mix DI frameworks within one module.
- Scope dependencies correctly (`@ViewModelScoped`, `@ActivityRetainedScoped`, `@Singleton`). Don't default everything to `@Singleton`.
- Inject interfaces, not concrete implementations, so tests can substitute fakes.

## Data & Networking
- Retrofit + OkHttp for REST. Wrap responses in a sealed `ApiResult` type; don't let `HttpException`/`IOException` leak into the UI layer.
- Centralize interceptors (auth, logging, retry) in one OkHttp client builder.
- Use Room for local persistence and expose `Flow<List<T>>` from DAOs for reactive queries.
- Use DataStore (Preferences or Proto) instead of `SharedPreferences` for new code.
- Never hardcode base URLs or API keys in source. Populate `BuildConfig` fields from `local.properties` or CI secrets.

## Gradle
- Use Version Catalogs (`libs.versions.toml`) instead of hardcoded dependency coordinates.
- Split large apps into modules (`:core`, `:feature-x`, `:data`, `:domain`) to keep build times reasonable and enforce architecture boundaries via module visibility.
- Keep `buildTypes` / `productFlavors` minimal. Push environment config into `BuildConfig` fields or manifest placeholders instead of a flavor explosion.

## Testing
- Unit test ViewModels and UseCases with JUnit + MockK (or Mockito) + `kotlinx-coroutines-test`.
- Use Turbine to assert on `Flow` emissions instead of manually collecting into a list.
- Favor fakes over mocks for repositories in ViewModel tests — cheaper to maintain as the interface evolves.
- Keep instrumented/Espresso tests focused on critical user flows; rely on unit tests for exhaustive branch coverage.

## Performance
- Use Baseline Profiles for startup-critical code paths.
- Flatten deep view hierarchies with `ConstraintLayout` (or move the screen to Compose).
- Profile with Android Studio Profiler / Perfetto before optimizing — don't guess where the bottleneck is.
- Enable `isMinifyEnabled = true` and `isShrinkResources = true` for release builds, with a maintained proguard-rules file per module.
- Never store an `Activity` (or any short-lived `Context`) inside a long-lived singleton — use `applicationContext` instead, to avoid leaks.

## Security
- Store tokens/secrets in `EncryptedSharedPreferences` or the Keystore, never plain `SharedPreferences`.
- Add a Network Security Config that disables cleartext traffic in release builds.
- Strip or gate verbose/debug logging (including anything with PII or tokens) out of release builds.

## Code Style
- Follow the official Kotlin style guide; enforce it with ktlint or detekt in CI.
- Prefer immutable data classes (`val`, not `var`) for models.
- Avoid ambiguous function names repeated across layers (e.g. multiple unrelated `getData()`); make responsibility clear from the name.

## Anti-patterns to Avoid
- God Activities/Fragments that own networking, business logic, and UI simultaneously.
- Mutable static/singleton state used as a substitute for a real state management solution.
- Passing `Activity`/`Fragment` instances into ViewModels or repositories.
- `LiveData.observeForever` without a matching `removeObserver` (leak).
- `runBlocking` on the main thread, or nested `runBlocking` calls anywhere.
