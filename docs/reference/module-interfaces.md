---
title: Module interfaces
last_updated: 2026-12-05
---

# Module interfaces

[Docs](../README.md) › Reference › Module interfaces

Prana has no web API. These are the public Kotlin interfaces that modules use to
talk to each other. All writes return `Outcome<T>`.

## `Outcome` and `AppError` (`:core:common`)

```kotlin
sealed interface Outcome<out T> {
    data class Success<out T>(val value: T) : Outcome<T>
    data class Failure(val error: AppError) : Outcome<Nothing>
}

sealed interface AppError { Storage, Network, Validation(message), Unknown }
```

Usage:

```kotlin
renameCount(id, "Gayatri 108")
    .onSuccess { closeDialog() }
    .onFailure { error -> _state.update { it.copy(error = error.toUiError()) } }
```

## `CountsRepository` (`:core:domain`)

| Method | Returns | Notes |
| --- | --- | --- |
| `observeCounts()` | `Flow<List<JapaCount>>` | Unsorted |
| `observeCount(id)` | `Flow<JapaCount?>` | Null once deleted |
| `observeSettings()` | `Flow<CounterSettings>` | Defaults if no row yet |
| `create(title, goal)` | `Outcome<Long>` | New id; starts at 0 |
| `rename(id, title)` | `Outcome<Unit>` | |
| `adjust(id, delta)` | `Outcome<Unit>` | Clamped at 0; records daily total |
| `setDone(id, done)` | `Outcome<Unit>` | Clamped at 0 |
| `updateCountSettings(id, goal, view, sound, haptics)` | `Outcome<Unit>` | Null = use default |
| `completeReached()` | `Outcome<Unit>` | Locks counts at their goal |
| `delete(id)` / `restore(count)` | `Outcome<Unit>` | Restore powers Undo |
| `updateSettings(settings)` | `Outcome<Unit>` | Global defaults |

## `GroupsRepository` (`:core:domain`)

| Method | Returns | Notes |
| --- | --- | --- |
| `observeGroups()` | `Flow<List<JapaGroup>>` | |
| `observeMembers()` | `Flow<List<GroupMember>>` | Only existing counts |
| `observeDailyTotals(groupId)` | `Flow<List<DayTotal>>` | Oldest first |
| `create(name, description, target, targetDate, countIds)` | `Outcome<Long>` | |
| `update(id, …, countIds)` | `Outcome<Unit>` | Syncs membership |
| `setCollapsed(id, collapsed)` | `Outcome<Unit>` | |
| `setGroupsForCount(countId, groupIds)` | `Outcome<Unit>` | |
| `reset(id)` | `Outcome<Unit>` | Sets every member count to 0 |
| `delete(id, deleteCounts)` | `Outcome<Unit>` | Optionally deletes member counts |

## Use cases (`:core:domain`)

| Counts | Groups |
| --- | --- |
| `ObserveSortedCountsUseCase`, `ObserveCountUseCase`, `ObserveCounterSettingsUseCase` | `ObserveCountListUseCase`, `ObserveGroupProgressUseCase` |
| `CreateCountUseCase`, `RenameCountUseCase` (trims) | `SaveGroupUseCase` (create or update) |
| `AdjustCountUseCase`, `SetDoneUseCase`, `ResetCountUseCase` | `SetGroupCollapsedUseCase`, `SetGroupsForCountUseCase` |
| `UpdateCountSettingsUseCase`, `UpdateCounterSettingsUseCase` | `ImportGroupUseCase` → `Imported`, `AlreadyExists`, `NotALink` |
| `CompleteReachedCountsUseCase`, `DeleteCountUseCase`, `RestoreCountUseCase` | |

## Feature entry point (`:feature:counter`)

```kotlin
fun NavGraphBuilder.counterSection(navController: NavController, onOpenMore: () -> Unit = {})
```

Routes: `CountListRoute` (start), `CounterRoute(countId)`, `GroupRoute(groupId)`,
`GroupInsightsRoute(groupId)`.

## User-facing errors

| `UiError` | Message |
| --- | --- |
| `Storage` | Couldn't save — please try again. |
| `Unknown` | Something went wrong. |
