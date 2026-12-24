# Count Groups — Shared Targets Across Counts

> **History.** The design as it was written, kept because other pages link to it. The code has moved on:
> [Building blocks](../architecture/05-building-blocks.md) says how it is now.

Status: **Implemented** (core/model JapaGroup, GroupsRepository, DB migration 3.sqm, feature/counter group UI)

Builds on [counter-redesign.md](counter-redesign.md).

## Summary

A **group** collects several counts toward one shared target, optionally by a target date. A count can belong to **many** groups. A group's progress is the **full total** of its counts; removing a count takes its total back out.

## 1. Group fields

| Field        | Stored | Notes |
|--------------|--------|-------|
| Name         | yes    | Required |
| Description  | yes    | Optional, one line under the name |
| Target count | yes    | Fixed number; never changes as counts are added |
| Target date  | yes    | Optional |
| Counts       | yes    | Any number, via membership (many-to-many) |
| Japas done   | derived | Sum of member counts' `done` |
| Days left    | derived | Today → target date (only if a date is set) |
| Daily pace   | derived | `ceil((target − done) / daysLeft)` (only if a date is set) |

## 2. Group header in the count list

With a target date:
```
│ ▾ Navaratri Sadhana                     ⋮ │
│   For family well-being                   │
│   2,700 / 10,000 japa                     │
│   ━━━━━━━━──────────────                  │
│   23 days left · ~318/day                 │
│     Gayatri            1,080 / 1,080 ✓  ⋮ │
│     Om Namah Shivaya     540            ⋮ │
```

Without a target date — no days/pace line, only japas:
```
│ ▾ Yearly 1 Lakh                         ⋮ │
│   12,450 / 100,000 japa                   │
│   ━━────────────────────                  │
```

Status line rules (date set):

| Situation | Shows |
|-----------|-------|
| Before date | `23 days left · ~318/day` |
| Due today | `Last day · 7,300 to go` |
| Target reached | `✓ Goal completed` (+ `· 4 days early` when dated) |
| Date passed, not reached | `Ended · 7,300 short` (error color) |

- Counting never stops at the group target; reaching it fires the goal haptic pattern once.
- Tap a header to collapse/expand (remembered per group).
- A count in several groups appears under each; every row opens the same counter.
- Counts in no group are listed after the groups, as today. Sort applies within each group and to ungrouped counts.

## 3. Completed section

A group moves to a **Completed (n)** section at the bottom of the list, collapsed by default, when its goal is completed **or** its target date has passed. Completed groups stay viewable and their counts stay usable.

## 4. Creating and editing groups

- `+` FAB offers **New count** / **New group**.
- New / edit group dialog:
  ```
  Name           [ Navaratri Sadhana      ]
  Description    [ For family well-being  ]
  Target count   [ 10000 ]
  Target date    [ 20 Dec 2026  📅 ]   (optional)
  Counts         ☑ Gayatri  ☑ Om Namah Shivaya  ☐ My Japa …
  ```
- Group ⋮ menu: **Edit**, **Reset all to 0** (confirm; resets member counts), **Delete** (confirm; asks *keep counts* or *delete counts too*).

## 5. Enroll / unenroll from a count

Count ⋮ menu (list) and ⚙ on the counter screen get **Groups…**:

```
┌──────────────────────────────┐
│  Groups for "Gayatri"        │
├──────────────────────────────┤
│  ☑ Navaratri Sadhana         │
│     2,700 / 10,000 · 23 days │
│  ☑ Yearly 1 Lakh             │
│     12,450 / 100,000         │
│  ☐ Ekadashi Vrat             │
│     0 / 1,008 · 5 days       │
├──────────────────────────────┤
│  + New group…                │
│              [Cancel] [Save] │
└──────────────────────────────┘
```

- Tick = enroll, untick = unenroll. `+ New group…` creates a group and enrolls this count.
- Completed groups are not offered (existing memberships stay).
- **Enroll** adds the count's full total to the group.
- **Unenroll** removes the membership; that count's total leaves the group. The count itself is untouched.
- **Re-enroll** brings the full total back.

## 6. Counter screen

One line per group the count belongs to:
```
Navaratri Sadhana · 2,701 / 10,000 · 23 days left
Yearly 1 Lakh · 12,451 / 100,000
```

## 7. Data model

> The first design. `collapsed` and `baseline` are gone since migration `21.sqm`; see
> [data models](../reference/data-models.md) for the current one.

```kotlin
data class JapaGroup(
    val id: Long,
    val name: String,
    val description: String?,
    val target: Int,
    val targetDate: LocalDate?,
    val createdAt: Instant,
    val collapsed: Boolean,
)

/** Membership: one row per (group, count). */
data class GroupMember(
    val groupId: Long,
    val countId: Long,
    val baseline: Int,   // count.done when enrolled
)

/** Derived for the UI. */
data class GroupProgress(
    val group: JapaGroup,
    val done: Int,               // Σ max(0, count.done − baseline)
    val daysLeft: Int?,          // null when no target date
    val dailyPace: Int?,         // null when no date or already complete
    val isCompleted: Boolean,    // done >= target
    val isEnded: Boolean,        // date passed and not completed
)
```

Contribution is clamped at 0, so resetting or lowering a count below its baseline never makes a group go negative. *Reset all to 0* on a group also resets each member's baseline to 0.

DB: new tables `japaGroupEntity` and `groupMemberEntity (groupId, countId, baseline, PRIMARY KEY(groupId, countId))`, both with `ON DELETE CASCADE` from their parents; migration `3.sqm` (v3 → v4) only creates tables — no data to carry over.

## 8. Decisions log

- Many groups per count: **yes**; group target stays constant.
- No target date: hide days/pace; show only japas.
- Daily pace line: **yes**.
- Finished or expired groups: move to **Completed**.
- Japa before enrolling: **counted** — groups always use each count's full total (changed after first release; was baseline-at-enroll).
- Enroll/unenroll available from each count.
- Group-level view/sound/haptics settings: **no** (global + per-count only).
- Nested groups: **no**.
