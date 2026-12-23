# Counter Redesign — Multiple Japa Counts

> **History.** The design as it was written, kept because other pages link to it. The code has moved on:
> [Building blocks](../architecture/05-building-blocks.md) says how it is now.

Status: **Implemented** (see feature/counter, core/model JapaCount, DB migration 2.sqm)

## Summary

Replace the single daily counter (bottom nav: Add / Remove / History, date-based history, daily target + total days) with a **list of named counts**. Each count has its own optional goal and its own view/sound/haptics settings, falling back to global defaults.

## 1. Count list (default page)

```
┌──────────────────────────────┐
│  Japa Counts        ⇅ Sort  ⚙ │
├──────────────────────────────┤
│  Om Namah Shivaya             │
│  540 / 1,080 · Started 3 Nov ⋮│  ← goal set: progress shown
│  ━━━━━━━━━──────────          │
│  Gayatri                      │
│  324 · Started 21 Nov       ⋮ │  ← no goal: just the count
├──────────────────────────────┤
│              ( + )            │
└──────────────────────────────┘
```

- Row: title, `done` (or `done / goal` + progress bar), "Started <date>", ⋮ menu.
- Over-goal row: `1,085 / 1,080 ✓`, full bar.
- Tap row → opens that count's counter screen.
- **⇅ Sort:** Japa count · Started date · Title, each asc/desc. Last choice remembered.
- **⋮ menu:**
  - Rename
  - Settings (per-count)
  - Reset to 0 (confirm dialog)
  - Delete (swipe-left also works; Undo snackbar)
- **+ New count (FAB):** dialog with title (required) and optional goal.
- No date-grouped history. Date is only the start date, used for display and sorting.

## 2. Counter screen

```
│  ←  Om Namah Shivaya       ⚙  │
│                               │
│            1,080              │
│     [ view-specific layout ]  │
```

Layout depends on the count's effective **View**:

| View      | Layout                                  | Direction |
|-----------|-----------------------------------------|-----------|
| Big Plus  | Dominant `+`, small `−`                 | Counts up from 0 |
| Big Minus | Dominant `−`, small `+`                 | Counts down from goal → 0 → negative |
| Classic   | Centered number, equal `+` / `−` buttons | Counts up from 0 |

- Tap the number to enter a value directly (kept from current design).

### Goals

- Optional, set per count.
- Counting **never stops** at the goal — just keep counting.
- On reaching goal: haptic pulse + "Goal reached ✓".
- Up views past goal: `1,085 / 1,080 ✓ +5 over`.
- Big Minus past goal: big number goes negative, e.g.
  ```
  Goal 1,080
      −5        ✓ Goal reached · 1,085 done
  ```
- **Big Minus requires a goal.** Choosing it on a count without one prompts to set a goal first.

### Storage rule

Only `done` is stored. Big Minus displays `goal − done` (may be negative). Switching views never loses progress, and sort-by-count always uses `done`.

## 3. Settings

**Global ⚙ (list page)** — defaults:

- Default view: Big Plus / Big Minus / Classic
- Click sound: on / off
- Haptics: on / off

**Per-count ⚙ (counter screen or ⋮ → Settings):**

- Goal: none / number
- View: Use default / Big Plus / Big Minus / Classic
- Click sound: Use default / On / Off
- Haptics: Use default / On / Off

Changing a global default affects every count still on "Use default".

## 4. Data model

```kotlin
data class JapaCount(
    val id: Long,
    val title: String,
    val done: Int,
    val goal: Int?,              // null = no goal
    val startedAt: Instant,
    val view: CounterViewMode?,  // null = use default
    val sound: Boolean?,         // null = use default
    val haptics: Boolean?,       // null = use default
)

enum class CounterViewMode { BIG_PLUS, BIG_MINUS, CLASSIC }

data class GlobalCounterSettings(
    val defaultView: CounterViewMode = CounterViewMode.BIG_PLUS,
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val sort: SortOption = SortOption(SortField.STARTED, descending = true),
)

enum class SortField { COUNT, STARTED, TITLE }
data class SortOption(val field: SortField, val descending: Boolean)
```

## 5. Migration

- Current count → one entry titled **"My Japa"**, current daily target as its goal, original start date as `startedAt`.
- Dropped: total-days goal, date-based history, bottom nav (Add / Remove / History).

## 6. Removed from current implementation

- `CounterView { ADD, REMOVE, HISTORY }` and the bottom `NavigationBar`
- `dailyTarget`, `totalDays`, `daysCompleted`, `history` in `CounterState`
- Increment cap at target (`canIncrement`)
