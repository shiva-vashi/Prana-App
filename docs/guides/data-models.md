---
title: Data models
last_updated: 2026-12-29
---

# Data models

[Docs](../README.md) › Data models

## Database schema

One SQLite file, `prana.db`, defined in
`core/database/src/commonMain/sqldelight/com/shivavashi/prana/database/`.

```mermaid
erDiagram
    japaCountEntity ||--o{ groupMemberEntity : "member of"
    japaGroupEntity ||--o{ groupMemberEntity : "has"
    japaCountEntity ||--o{ dailyCountEntity : "per day"
    sankalpaEntity ||--|{ sankalpaActionEntity : "asks for"
    sankalpaEntity ||--o{ sankalpaTickEntity : "ticked"
    sankalpaEntity ||--o{ sankalpaAmountEntity : "added per day"

    japaCountEntity {
        INTEGER id PK
        TEXT title
        INTEGER done
        INTEGER goal "nullable"
        INTEGER startedAt "epoch ms"
        TEXT viewMode "nullable override"
        INTEGER sound "nullable override"
        INTEGER haptics "nullable override"
        INTEGER completedAt "nullable, epoch ms"
    }
    japaGroupEntity {
        INTEGER id PK
        TEXT name
        TEXT description "nullable"
        INTEGER target
        TEXT targetDate "nullable, yyyy-MM-dd"
        INTEGER createdAt "epoch ms"
    }
    groupMemberEntity {
        INTEGER groupId PK
        INTEGER countId PK
    }
    dailyCountEntity {
        INTEGER countId PK
        TEXT day PK "yyyy-MM-dd local"
        INTEGER amount
    }
    deletedCountEntity {
        INTEGER id PK "the count's own id"
        TEXT title "empty if deleted before names were kept"
        INTEGER done
        INTEGER goal "nullable"
        INTEGER startedAt "epoch ms"
        TEXT viewMode "nullable override"
        INTEGER sound "nullable override"
        INTEGER haptics "nullable override"
        INTEGER completedAt "nullable, epoch ms"
        INTEGER deletedAt "epoch ms, null if deleted before names were kept"
    }
    counterSettingsEntity {
        INTEGER id PK "always 0"
        TEXT defaultView
        INTEGER sound
        INTEGER haptics
        TEXT sortField
        INTEGER sortDescending
        TEXT themeMode
        INTEGER keepScreenOn
        INTEGER showShortcuts
        INTEGER showEyesClosed
    }
    lastCountedEntity {
        INTEGER id PK "always 0"
        INTEGER countId "the count that japa was last added to"
    }
    shortcutsEntity {
        INTEGER id PK "always 0"
        TEXT chosen "shortcut ids with a space between them"
    }
    sankalpaEntity {
        INTEGER id PK
        TEXT name
        TEXT intention "can be empty"
        INTEGER lengthDays "in days, weeks or months, by its rhythm"
        TEXT startDay "yyyy-MM-dd local"
        INTEGER restartOnMiss
        TEXT status "ACTIVE, COMPLETED, ENDED"
        TEXT closedDay "null while active"
        INTEGER keptDays "0 while active"
        INTEGER missedDays "0 while active"
        TEXT rhythm "DAILY, WEEKLY, MONTHLY, ONCE"
        INTEGER weekdays "bits, 1 is Monday; 0 unless WEEKLY"
        INTEGER monthDay "1 to 31, null for any day"
        INTEGER target "the number to reach, null for actions"
        INTEGER countsJapa "japa counts towards the target"
        TEXT pastMarks "1 kept, 0 missed; empty if not edited"
        INTEGER pastMissed
        TEXT resumeDay "null if not edited"
        INTEGER earlierKept
        INTEGER earlierMissed
    }
    sankalpaActionEntity {
        INTEGER vowId PK
        INTEGER position PK "from 0"
        TEXT title
    }
    sankalpaTickEntity {
        INTEGER vowId PK
        TEXT day PK "yyyy-MM-dd local"
        INTEGER position PK "the action that was ticked"
    }
    sankalpaAmountEntity {
        INTEGER vowId PK
        TEXT day PK "yyyy-MM-dd local"
        INTEGER amount
    }
    silenceEntity {
        INTEGER id PK
        INTEGER startedAt "epoch ms"
        TEXT day "yyyy-MM-dd local"
        INTEGER plannedSeconds "6 to 10800"
        INTEGER actualSeconds "null while it runs"
        INTEGER thoughts "null until the form is saved"
        INTEGER attempts "null until the form is saved"
        TEXT note "can be empty"
        TEXT taps "seconds at which a thought was tapped, such as 12 95"
    }
    lotusEntity {
        INTEGER id PK "always 0"
        INTEGER carried "japa without days, from an older backup"
        INTEGER added "the user's edit of the total, can be negative"
        INTEGER seen "total the pond last showed, null before"
    }
    breathEntity {
        INTEGER id PK "always 0"
        TEXT pattern "EVEN, BOX, OM"
        INTEGER boxSeconds "2 to 20"
        INTEGER omSeconds "7, 14, 21, 28 or 35"
        REAL minutes "0.1 to 60"
    }
    reminderEntity {
        INTEGER id PK
        INTEGER isOn
        INTEGER minuteOfDay "0 to 1439, local time"
        INTEGER days "bits, 1 is Monday"
        INTEGER vowId "null for any japa"
        INTEGER everyMinutes "10 to 720, null for once a day"
        INTEGER untilMinuteOfDay "null for once a day"
    }
```

- There are no SQL foreign keys. Memberships and daily rows outlive a deleted count on purpose, so Undo and Restore bring
  them back; reads of groups join against existing counts.
- `deletedCountEntity` has a deleted count until it is restored or erased. See
  [Deleting and restoring a count](how-it-works.md#deleting-and-restoring-a-count).
- `dailyCountEntity` has the days of counts that are gone for good under `countId` 0, added up. No count has that id.
- `breathEntity`, `lastCountedEntity`, `shortcutsEntity` and `lotusEntity` have no row until there is something to keep.
- `lastCountedEntity` is for Home's **Last count** shortcut. Undoing, typing a total or resetting doesn't change it.
- `shortcutsEntity`: without a row Home has the default shortcuts; an empty text means none. An id is fixed, such as
  `silence.insights` or `breathe:OM`, or a `ShortcutTarget` with a row's id, such as `count:7`. Ids never change, and one
  that nothing offers is not shown, so new pages need no migration.
- `sankalpaActionEntity` of a vow with a `target` has one row, what is counted, such as "verses", or "japa" if it counts
  japa. Backup files have it the same way. In the app it is `VowTarget.unit`, and `Vow.actions` is empty
  (`Vow.storedActions`).
- `keptDays` and `missedDays` of `sankalpaEntity` and of backup files count turns, which can be weeks or months. In the
  app they are `Vow.keptTurns` and `missedTurns`.
- `pastMarks` to `earlierMissed` of `sankalpaEntity` are `Vow.past`, the results from before an edit. `pastMarks` has a 1 for each
  kept turn and a 0 for each missed one. See [Keeping a sankalpa](how-it-works.md#keeping-a-sankalpa).
- `sankalpaAmountEntity` of an active vow that counts japa has only what no daily row holds: what an older backup brought from
  deleted counts, and what was counted before Japa insights were erased. The rest is read from `dailyCountEntity`. See [Keeping a sankalpa](how-it-works.md#keeping-a-sankalpa).
- `lotusEntity`: see [Growing the lotus](how-it-works.md#growing-the-lotus).

### Widget buttons

These are in preferences, not in the database:

- `widget_shortcuts`: for each widget id the `Shortcut` names in the user's order, with `HOME_SHORTCUTS_HERE` in the place
  of Home's shortcuts if it shows them. `HOME_SHORTCUTS`, from before they could be moved, means first. The key `restored` holds choices from a backup that wait for the next widgets the user adds.
- `widget_home_shortcuts`: the id, icon name and name of Home's shortcuts, only while a widget shows them.

The names of `Shortcut` can never change, because backup files hold them.

### Rules enforced in SQL

| Rule | Query |
| --- | --- |
| `done` never below zero | `adjust`, `setDone` use `max(0, …)` |
| Locked counts don't change | `adjust`, `setDone` have `WHERE completedAt IS NULL`; only `undoReset` still adds back what a reset took |
| Lock counts at goal | `completeReached` sets `completedAt` where `done >= goal` |
| A goal above `done`, or none, unlocks | `updateCountSettings` clears `completedAt` unless `done >= goal` |
| Group reset unlocks | `resetCountsOfGroup` sets `done = 0` and `completedAt = NULL` |
| Daily history | `ensureDaily` + `addDaily` record net change per local day, in the time zone current at the write; an edit of the number is a correction and is recorded too, down to 0; `reset` and `undoReset` aren't |
| A closed vow never changes | `closeVow`, `tick`, `untick` and `setAmount` change only a vow with status `ACTIVE`, and an edit asks `isActive` first; only `restore` (Undo) puts one back as it was |
| One open silence | `startSession` does nothing while a session has no form; `endSession` sets the length once |
| Taps count only during a silence | `addTap` changes only a session that is still running, `SilenceUseCases.countThought` stops at 9,999 |
| One count's history | `dailyForCount` returns its rows in day order |
| One settings row | `upsertSettings` writes `id = 0` |

A day is active when its net amount is above 0. A streak is active days in a row; the current one still stands while
today has nothing but yesterday did. Days before daily recording began are only in `done`.

## Domain models

The data classes are in `:core:model` and follow the tables above. A count's `view`, `sound` and `haptics` fall back to
`CounterSettings` when null.

### Derived values

- `LotusGrowth`: for each `PondSection`, `flowersEver` = total japa / `japaPerFlower`; `flowers` = that % 100 (violet: all of them); `japaTowardsNext` = total % `japaPerFlower`; `progress` is its share, never quite 1.
- `Count.malas` = `done / 108`; `Count.beads` = `done % 108`, the beads in the current mala.
- `GroupProgress.done` = sum of `count.done` over members.
- `daysLeft` = days from today to `targetDate`; negative once passed.
- `dailyPace` = `ceil(remaining / (daysLeft + 1))`; null if no date, complete or ended.
- `isFinished` = complete or ended → shown in the Completed section.

## Backup file

**More → Back up and restore** writes one UTF-8 JSON file, at most 20 MB, named
`prana-backup-yyyy-MM-dd.json`. `BackupFormat` (`:core:data`) has its own
classes, so a database change doesn't change the file. It is not encrypted.

| Key | Content |
| --- | --- |
| `format`, `version` | `"prana-backup"`, `14` |
| `createdAt` | Epoch ms |
| `counts` | `id`, `title`, `done`, `goal`, `startedAt`, `view`, `sound`, `haptics`, `completedAt` |
| `groups` | `id`, `name`, `description`, `target`, `targetDate`, `createdAt` |
| `deletedCounts` | Each a `count`, with the keys of `counts`, and `deletedAt`: `null` if it was deleted before names were kept |
| `members` | `groupId`, `countId`, also of deleted counts |
| `daily` | `countId` (0 for counts that are gone for good), `day` (`yyyy-MM-dd`), `amount` (net, can be negative) |
| `settings` | `defaultView`, `sound`, `haptics`, `sortField`, `sortDescending`, `theme`, `keepScreenOn`, `showShortcuts`, `showEyesClosed` |
| `vows` | `id`, `name`, `intention`, `actions` (texts), `lengthDays`, `startDay`, `restartOnMiss`, `status`, `closedDay`, `keptDays`, `missedDays`, `done` (each a `day` and its ticked `actions`, as positions from 0), `rhythm`, `weekdays` (1 is Monday), `monthDay`, `target`, `countsJapa`, `amounts` (each a `day` and its `amount`), `past` (`marks`, `missed`, `resumeDay`, `earlierKept`, `earlierMissed`: the results from before an edit) or `null` |
| `lotusCarried` | Japa without days, for the lotus pond (can be negative) |
| `lotusAdded` | What the user added to the pond by editing its total (can be negative) |
| `silence` | Saved sessions: `id`, `startedAt`, `day`, `plannedSeconds`, `actualSeconds`, `thoughts`, `attempts`, `note`, `taps` (seconds from the start) |
| `breath` | Last choices on the Breathe page: `pattern`, `boxSeconds`, `omSeconds`, `minutes`; or `null` |
| `lastCountedId` | The count last counted on, or `null` |
| `shortcuts` | The ids of Home's shortcuts, in order, or `null` if none were ever chosen |
| `widgets` | One for each placed widget, 100 at most: `sections` (the names of `Shortcut` in `:feature:widget`, in order), `homeShortcuts` (whether it shows Home's shortcuts) and `homeShortcutsAt` (how many sections come before those; 0 without them) |

Times are epoch ms; optional values are `null`. Ids are kept, so links stay intact.

**Not in the file:** reminders, an open silence, what the pond last showed,
and widget choices that still wait for a widget.

**Older files** are still read. What a version added is missing before it:

| Version | Added or changed | Without it |
| --- | --- | --- |
| 2 | `vows`, `lotusCarried` | None; 0 |
| 3 | `lotusAdded` | 0 |
| 4 | A vow has actions instead of an amount of japa | Turned into one action, such as "108 japa", ticked on the days it was reached |
| 5 | `silence` | No sessions |
| 6 | `breath`, `lastCountedId` | The phone's Breathe choices stay; no last count |
| 7 | `shortcuts` | The phone's own stay, except those to a count, group or sankalpa |
| 8 | `widgets` | The phone's widgets stay as they are |
| 9 | No `collapsed` of a group or `baseline` of a membership | Older files must have them; they are left out when reading |
| 10 | `showEyesClosed` in `settings` | `true` |
| 11 | `homeShortcutsAt` in `widgets` | 0: Home's shortcuts come first |
| 12 | `rhythm` to `amounts` of a vow | Every vow is daily |
| 13 | `deletedCounts`, with their `members` and `daily` rows, and `daily` rows of count 0 | None; `lotusCarried` has their sum |
| 14 | `past` of a vow | It was never edited |

`taps`, `homeShortcutsAt`, `keepScreenOn`, `showShortcuts` and `showEyesClosed` may be missing; the last three default to
`true`. Files saved before the
volume keys stopped counting also have `volumeKeys` in `settings`; it is accepted and ignored.

**A file is rejected**, and nothing changes, if it:

- is too large, isn't valid UTF-8 JSON with exactly these keys (apart from the optional ones), or has a higher `version`
- repeats an id, membership or count's day, or points at a missing count or group
- has a widget that would show nothing or a section twice, or Home's shortcuts at a place it doesn't have
- holds impossible terms of a vow, a silence or Breathe, an unknown enum name, a bad date, a negative number (except
  `amount`, `lotusCarried` and `lotusAdded`) or a text over 10,000 characters

Three things are tolerated: a group's target date outside the years 1 to 9999 is left out, a shortcut to something not in
the file is left out, and an unknown section or shortcut id is kept but not shown.

**Restore** replaces every table except `reminderEntity` in one transaction; `breathEntity` only if the file has `breath`. A
reminder's `vowId` is cleared when the restored sankalpa with that id isn't the one it was for. The widgets' buttons
follow after the transaction; if only they fail, that is logged and the restore still succeeds.

## Group share links

`GroupShare` builds and parses links. Only the group's definition travels.

| Param | Field | Required | Limit |
| --- | --- | --- | --- |
| `n` | name | Yes | 60 chars |
| `t` | target | Yes | 1 to 99,999,999 |
| `d` | target date `yyyy-MM-dd` | No | Years 1 to 9999; any other date is left out |
| `s` | description | No | 120 chars |

Example:

```text
prana://group?n=Navaratri%20japa&t=108000&d=2026-10-20&s=Family%20goal
https://shiva-vashi.github.io/Prana-App/g.html?n=Navaratri%20japa&t=108000&d=2026-10-20
```

The limits are those of the group dialog (`CountGroup.kt`), and `docs/g.html` shows the same. A longer name or description is
cut, so links made by older versions still work.

`parse` finds a link anywhere in pasted text, so a whole shared message works.
