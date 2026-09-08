---
description: 'Jetpack Compose UI best practices: state hoisting, recomposition performance, side effects, navigation, theming, and testing.'
applyTo: '**/*.kt'
---

# Jetpack Compose Best Practices

Context for the AI: Compose UI + Material3, on top of a ViewModel-driven architecture (see the Android rules file for the layers below Compose). Assume the developer already knows Compose basics — focus on correctness under recomposition and idiomatic modern patterns.

## State Management
- Hoist state: composables should be stateless where possible. The caller owns state and passes it down with an event lambda (`value: T, onValueChange: (T) -> Unit`).
- Use `remember` for state scoped to composition; use `rememberSaveable` for state that must survive configuration changes or process death.
- Collect ViewModel `StateFlow` with `collectAsStateWithLifecycle()`, not plain `collectAsState()`, so collection pauses when the screen isn't `STARTED`.
- Model one immutable UI state class per screen. Don't scatter `remember { mutableStateOf(...) }` for business-relevant state across many composables — that belongs in the ViewModel.
- Use `derivedStateOf` for values computed from other state and read during composition, to avoid recomputing on every recomposition.

## Recomposition & Performance
- Mark parameter data classes `@Immutable` or `@Stable` when they genuinely are, so the compiler can skip recomposition when nothing changed.
- Avoid allocating unstable lambdas inside hot paths (e.g. inside `LazyColumn` items) that capture frequently-changing state; hoist stable lambda references where practical.
- Always pass a stable `key` (e.g. an item ID) to `items()` in `LazyColumn`/`LazyRow`, never the list index, so item identity survives reordering or insertion.
- Don't do heavy computation directly in a composable body — compute it in `remember`/`derivedStateOf` or the ViewModel and pass the result down.
- Check recomposition counts (Layout Inspector) on hot screens before micro-optimizing further.

## Side Effects
- `LaunchedEffect(key)` for coroutine-based effects tied to composition lifecycle (one-time navigation, animations triggered by state).
- `DisposableEffect` for effects needing explicit cleanup (listeners, broadcast receivers).
- `SideEffect` only for publishing Compose state to non-Compose code on every successful recomposition.
- `rememberCoroutineScope()` for coroutines launched from callbacks (click handlers) — not `LaunchedEffect`, which is tied to composition.
- Never trigger navigation or other one-off events directly during composition. Model them as a `SharedFlow`/event channel collected inside a `LaunchedEffect`.

## Navigation
- Use Navigation-Compose with a sealed class or typed route definition instead of raw string routes with manual argument parsing.
- Keep a single top-level `NavHost`. Only nest additional `NavHost`s for intentional nested graphs (e.g. bottom nav tabs).

## Theming & Design
- Centralize `Color`, `Typography`, and `Shape` in one `MaterialTheme` wrapper. Don't hardcode colors or dp values inside feature composables.
- Support dynamic color (Material You) behind an Android-version check, with a static fallback palette for older devices.
- Every public composable should take `modifier: Modifier = Modifier` as the first optional parameter, and apply it before internal modifiers so callers can override layout/padding.

## Lists & Layout
- Prefer `LazyColumn`/`LazyRow`/`LazyVerticalGrid` over manually building many composables for large collections.
- Use `contentPadding` on Lazy layouts instead of wrapping them in a padded `Column`, to keep edge-to-edge scrolling correct.
- Avoid nesting two scrollable containers of the same orientation (e.g. `LazyColumn` inside a vertically-scrolling `Column`).

## Testing
- Use `createComposeRule()` / `createAndroidComposeRule()` with semantics-based finders (`onNodeWithText`, `onNodeWithContentDescription`) instead of relying on implementation details.
- Add `testTag` only when no accessible semantic property already identifies the node.
- Use `mainClock.advanceTimeBy(...)` for animation-driven tests instead of `Thread.sleep`.

## Accessibility
- Provide `contentDescription` for every meaningful icon/image; set it explicitly to `null` for purely decorative ones.
- Group related semantics with `Modifier.semantics(mergeDescendants = true)` so a compound component reads as one unit to TalkBack.
- Respect the 48dp minimum touch target even for custom-drawn interactive elements.

## Anti-patterns to Avoid
- Business logic (network calls, database access) inside a composable.
- Passing an entire ViewModel deep into the composable tree instead of just the state and lambdas a child actually needs — this breaks previews and makes testing harder.
- Using `mutableStateOf` in a composable for state that should live in a `StateFlow` in the ViewModel (loses process-death survival and testability).
- Reaching for `AndroidView` interop when a native Compose equivalent already exists.
- Skipping `@Preview` — every non-trivial composable should have at least one preview for fast iteration.
