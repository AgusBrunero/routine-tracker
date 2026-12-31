# AGENTS.md — AI Agent Engineering & Architecture Guidelines

This file serves as the single source of truth for AI agents (and human contributors) working on the **RoutineTracker** codebase. All generated code, refactorings, and architectural decisions MUST comply with the rules set forth in this document.

---

## 1. Project Purpose & Core Vision

**RoutineTracker** is an offline-first, privacy-focused Android application for tracking daily routines and habits.
- **Data Privacy & Ownership**: All user data resides strictly on the local device. There is NO backend server and NO cloud database in the MVP.
- **Core Functionality**: Managing routines, logging daily items (checkbox, numeric, rating), custom recurrence rules (Google Calendar-style), uncompleted item carry-over, reminder notifications, and local analytics/charts.
- **Performance & Reliability**: Zero lag on main thread UI, seamless offline operations, deterministic background alarm scheduling.

---

## 2. Architectural Principles

The app follows **Modern Android Architecture** guidelines using standard Jetpack components:

1. **Layering & Separation of Concerns**:
   - **UI Layer**: Jetpack Compose UI + ViewModels + UI State interfaces. Emits user intents to ViewModels and renders immutable state.
   - **Domain Layer**: Pure Kotlin use cases / evaluator engines (e.g., `RecurrenceEvaluator`, `CarryOverEngine`) for non-trivial business logic. No Android framework dependencies in pure domain components.
   - **Data Layer**: Repositories, Room DAOs, DataStore, Alarm/Notification managers. Exposes domain models via Kotlin `Flow`.
2. **Single Module (MVP Scope)**:
   - All code resides in the `:app` module under package `com.agusbrunero.routinetracker`.
   - Maintain clear package boundaries (`core/` vs `features/`) to allow future multi-module extraction if needed.
3. **Unidirectional Data Flow (UDF)**:
   - UI emits `UserIntent` / calls ViewModel methods.
   - ViewModel updates internal `MutableStateFlow<UiState>` private state.
   - UI collects `StateFlow<UiState>` using `collectAsStateWithLifecycle()`.
4. **Offline-First Data Flow**:
   - The local Room database is the **Single Source of Truth (SSOT)**.
   - UI views never write to local in-memory variables as primary state; updates write to Room, which emits updated data back to the UI via `Flow`.

---

## 3. Kotlin & Asynchronous Programming Conventions

- **Null Safety**: Avoid non-null assertions (`!!`). Use safe calls (`?.`), Elvis operators (`?:`), or `checkNotNull()` / `requireNotNull()` with descriptive messages.
- **Coroutines & Flow**:
  - Always pass `CoroutineDispatcher` via Hilt injection (e.g., `@IoDispatcher dispatcher: CoroutineDispatcher`) for testability. Never hardcode `Dispatchers.IO` or `Dispatchers.Default` directly in classes.
  - Repository methods returning streams MUST return `Flow<T>`.
  - Suspend functions should be main-safe (switch dispatchers internally if doing disk/computational work).
  - Use `StateFlow` for state exposure in ViewModels with `SharingStarted.WhileSubsubscribed(5_000)`.
- **Immutability**:
  - Use `val` everywhere. Avoid `var` unless strictly required inside local algorithms.
  - Data classes and domain models must be immutable. Use `.copy()` for updates.
  - Use immutable Kotlin collections (`List`, `Set`, `Map`) in public signatures.

---

## 4. Jetpack Compose Conventions

- **Stateless Composables**:
  - Screen composables manage ViewModel integration.
  - Content composables must be stateless: accept state objects / parameters and lambda event callbacks (e.g., `onItemClick: (Long) -> Unit`).
- **State Hoisting**:
  - Hoist state up to the closest common ancestor or ViewModel.
  - Do not pass ViewModel instances down into child composables. Pass primitive state or immutable UI state data classes and lambda callbacks.
- **Preview Support**:
  - Every UI component MUST have `@Preview` functions (light and dark mode).
  - Use `@PreviewParameter` for complex preview data sources.
- **Performance & Recomposition**:
  - Mark immutable UI state parameters with `@Immutable` or `@Stable` annotations if necessary.
  - Use `remember` and `derivedStateOf` appropriately for calculated UI properties.
  - Avoid heavy computations inside Composable bodies.
- **Design System & Styling**:
  - Use Material 3 (`androidx.compose.material3`) tokens (`MaterialTheme.colorScheme`, `MaterialTheme.typography`, `MaterialTheme.shapes`).
  - Do NOT hardcode colors or dimensions (`dp`/`sp`). Use central theme/dimension tokens.
- **Minimal UI copy and icon actions**:
  - Keep visible text minimal. Omit redundant titles, labels and instructions when the interaction is clear without them. Use a familiar symbol alone when it communicates the action clearly.
  - Give every icon-only button a concise, localized Material 3 tooltip on long press and pointer hover. Keep an equivalent accessible label for screen readers. Never require a tooltip to understand an ambiguous action.

---

## 5. Room Database Conventions

- **Entities**:
  - Tables must use snake_case names (e.g., `@Entity(tableName = "routines")`).
  - Primary keys should be auto-generated `Long` IDs or standard UUID strings.
  - Use explicit column names (`@ColumnInfo(name = "created_at")`).
- **DAOs**:
  - Queries returning streams MUST return `Flow<T>`.
  - Use `@Upsert` for insert/update operations.
  - Use `@Transaction` for multi-step DAO operations or relations.
- **TypeConverters**:
  - Use custom `TypeConverter` for dates (`LocalDate`, `LocalTime`), Enums, and custom value types. Store dates as `String` ISO-8601 (`YYYY-MM-DD`) or Epoch Milliseconds `Long`.
- **Database Migrations Rule**:
  - NEVER use `fallbackToDestructiveMigration()` in production releases.
  - Every schema version bump MUST include an explicit `Migration` object and a corresponding Room Migration test using `MigrationTestHelper`.

---

## 6. Hilt Dependency Injection Conventions

- **Scope Management**:
  - Application-wide singletons (Database, DataStore, Repositories) use `@Singleton` and `@InstallIn(SingletonComponent::class)`.
  - ViewModels use `@HiltViewModel` and constructor injection.
- **Field Injection**:
  - Field injection (`@Inject lateinit var ...`) is allowed ONLY in Android entry points (`Application`, `MainActivity`, `BroadcastReceiver`).
  - All other dependencies MUST use constructor injection.
- **Interface Binding**:
  - Bind repository interfaces to implementations using `@Binds` in abstract Hilt `@Module` classes.
- **Custom Dispatchers Module**:
  - Inject dispatchers via custom qualifiers (`@IoDispatcher`, `@DefaultDispatcher`, `@MainDispatcher`).

---

## 7. Package Structure Guidelines

```
com.agusbrunero.routinetracker/
├── RoutineTrackerApplication.kt
├── MainActivity.kt
├── core/
│   ├── database/          # Room DB, Entities, DAOs, Converters
│   ├── datastore/         # DataStore preferences
│   ├── notifications/     # AlarmManager, WorkManager, Receivers, NotificationHelper
│   ├── model/             # Core domain models & Enums
│   ├── ui/                # Theme, components, base UI wrappers
│   └── util/              # DateTime formatters, Dispatchers module
├── features/
│   ├── agenda/            # Daily agenda view, item check-off, carry-over items
│   ├── routines/          # Routine creation, editing, list management
│   ├── analytics/         # Progress stats, Vico charts, streaks
│   └── settings/          # App settings, preferences
└── navigation/            # Type-safe Navigation Compose graphs & routes
```

---

## 8. Notifications & Background Execution Rules

- **AlarmManager for Reminders**:
  - Scheduled routine reminders require precise user notification. Use `AlarmManager.setExactAndAllowWhileIdle()` or `setAlarmClock()`.
  - Check and request `SCHEDULE_EXACT_ALARM` and `POST_NOTIFICATIONS` permissions cleanly on Android 13+ (API 33+).
  - Always handle `ACTION_BOOT_COMPLETED` via a `BootReceiver` to reschedule active alarms upon device restart.
- **WorkManager for Daily Maintenance**:
  - Use `PeriodicWorkRequest` or daily `OneTimeWorkRequest` to execute background carry-over processing and data cleanup at midnight.
  - Ensure workers use `HiltWorker` for dependency injection.

---

## 9. Recurrence & Carry-Over Rules

- **Recurrence Frequency**:
  - Daily & Weekly are consolidated under custom recurrence logic:
    - **Daily**: Custom recurrence selecting specific/all days of the week (e.g., Mon-Sun).
    - **Weekly**: Custom recurrence selecting specific day(s) of the week.
    - **Monthly**: Scheduled on specific day of month (1-31).
    - **Yearly**: Scheduled on specific month/day.
    - **One-time**: Scheduled on a single `LocalDate`.
- **Carry-Over Logic**:
  - Carry-over items are uncompleted routine items from day $D-1$ with `carryOverEnabled == true`.
  - They appear on day $D$'s agenda marked with a visual indicator (`isCarriedOver = true`).
  - Completing a carried-over item marks the original date $D-1$ (or target instance) as completed without mutating historical scheduled rules.

---

## 10. Testing Expectations

- **Unit Testing**:
  - Every ViewModel, Repository, and pure domain engine (`RecurrenceEvaluator`, `CarryOverEngine`) MUST have unit tests.
  - Use `kotlinx.coroutines.test` (`runTest`, `StandardTestDispatcher`) for coroutines.
  - Use `Turbine` for testing `Flow` emissions.
  - Use `MockK` or fake implementations for repository dependencies.
- **DAO Testing**:
  - Room DAOs must be tested using in-memory Room database instances (`Room.inMemoryDatabaseBuilder`) in `androidTest`.
- **UI Testing**:
  - Key composable screens must have UI test coverage utilizing `ComposeTestRule`.

---

## 11. Git Workflow & Definition of Done

- **Branch Naming**:
  - `feature/feature-name`, `fix/bug-description`, `refactor/refactor-scope`.
- **Commit Messages**:
  - Follow Conventional Commits: `feat:`, `fix:`, `docs:`, `style:`, `refactor:`, `test:`, `chore:`.
- **Definition of Done (DoD)**:
  1. Code builds with zero warnings or errors.
  2. All existing and new unit tests pass.
  3. No hardcoded string literals or inline colors in UI (use `strings.xml` and MaterialTheme tokens).
  4. Room database changes include a migration script and migration test.
  5. UI screens include `@Preview` representations.
  6. Code conforms strictly to `AGENTS.md` guidelines.

---

## 12. Avoiding Unnecessary Complexity (KISS / YAGNI)

- Do NOT invent custom framework wrappers around standard Jetpack tools. Use standard Compose, Hilt, Room, and Navigation APIs.
- Do NOT create unnecessary interface abstractions for single-impl classes unless required for testing or dependency injection bounds.
- Keep the architecture single-module until project scale strictly demands multi-module separation.
