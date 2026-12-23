# Japa master page and group view

> **History.** The design as it was written, kept because other pages link to it. The code has moved on:
> [Building blocks](../architecture/05-building-blocks.md) says how it is now.

Status: **Built.** The code is in `feature/counter` (`list/`).

## Why

The Japa list today mixes groups and their counts on one page. As groups gather a count per day, the page gets long and hard to scan. The plan has two parts:

- A **master page** that shows only groups and the counts that aren't in a group.
- A **group page** that shows the counts of one group, split into **Active** and **Completed**.

## How counts work today

These rules already exist in the code, and the design keeps them.

- When you add a count from a group, it is named with the current date and opens straight away (`CountListViewModel.createCount` with `defaultCountTitle`).
- Its target defaults to the group's daily pace (`dailyPace`).
- A count can be in more than one group (`setGroupsForCount` takes a set).

## Master page (Japa)

```
┌──────────────────────────────────┐
│ Japa                    ⋮  (+)   │
├──────────────────────────────────┤
│ ACTIVE                      ▴    │
│ ┌──────────────────────────────┐ │
│ │ Navaratri Sadhana         ›  │ │
│ │ 62,400 / 1,00,000 · 9 days   │ │
│ │ ████████████░░░░░░  62%      │ │
│ └──────────────────────────────┘ │
│  Gayatri            2,160 / 10k  │
│  Om Namah Shivaya   5,400        │
│                                  │
│ COMPLETED (3)               ▾    │
└──────────────────────────────────┘
```

- **Group row:** name, done against the target, days left (when there's a target date) and a progress bar.
  - Tap: opens the group page.
  - Long press: Edit, Export, Insights, Delete.
- **Count row:** name, done against its target (or the total if it has no target).
  - Tap: opens the counter, as today.
  - Only counts that aren't in any group appear here; grouped counts live on their group's page.
- **Active:** groups and counts that haven't reached their target, groups first, then counts. Counts with no target always stay here. Open by default.
- **Completed:** groups and counts that have reached their target, marked ✓, groups first. **Collapsed** by default.
- **+ button:** New count, New group, Import from link.
- **Empty state:** "Start your first japa", with New count and New group.

## Group page (new)

```
┌──────────────────────────────────┐
│ ←  Navaratri Sadhana    📊  ⋮    │
│ 62,400 / 1,00,000 · 9 days left  │
│ ████████████░░░░░░  62%          │
├──────────────────────────────────┤
│ ACTIVE (2)                       │
│  28 Nov 2026          3,240 / 10k│
│  25 Nov 2026          8,100 / 10k│
│  + New count (today)             │
│                                  │
│ COMPLETED (3)               ▾    │
└──────────────────────────────────┘
```

### Header

- The group name, done against the target, days left and a progress bar.
- **📊** opens the existing Insights page.
- **⋮** has Edit, Export and Delete.

### Active

Counts **below their target**, newest first.

- A past day that fell short stays here as **pending** until it reaches its target.
- Counts with no target can never complete, so they always stay in Active. They show the total only, with no "/ target".
- Tapping a count opens the counter.

### Completed

Counts that have **reached their target**, marked ✓ and listed newest first.

- The section is **collapsed by default**; tap its header to expand it.

### Moving between the sections

This happens automatically, worked out from `done >= target`:

- A count moves to Completed when it reaches its target.
- It moves back to Active if it is reset or its target is raised.

There is no stored "completed" flag and no database change.

### + New count

- Reuses the existing create logic: the name is the current date and the target is the daily pace.
- On the group page it **does not open the counter**. The new count just appears at the top of Active, and you tap it when you want to count.
- It never opens an existing count either; each tap adds a new count.

## Navigation

- Add `GroupRoute(groupId)` in `CounterNavigation.kt`.
- Master page → group page → counter, and back.
- The group page links to `GroupInsightsRoute`.
- Deleting the group from its own page goes back to the master page.

## Code shape (when built)

| Piece | What |
|---|---|
| `GroupViewModel` + contract | MVI. Watches the group's progress and its counts, and splits them into `active` and `completed`. |
| `GroupScreen` | Header, the two sections and the + action. |
| `CountListScreen` | Shows group rows (summary only) and ungrouped counts. Group rows navigate instead of expanding. |
| Use cases | Reuse `ObserveGroupInsightsUseCase` and the existing counts flow. Add a small split function so it can be unit-tested. |
| Tests | ViewModel tests for the split and the + behaviour. Roborazzi baselines for the master page and the group page (light and dark). |

No schema change is needed.

## Decided

- **A count in several groups** shows on each of those groups' pages and adds to each total.
- **+ New count** on the group page doesn't open anything; the count is added to the list.
- **Master page** has two sections, Active and Completed, each holding both groups and ungrouped counts (groups first).
- **Completed sections** (master and group page) are collapsed by default.
