---
title: Data models
last_updated: 2026-12-23
---

# Data models

[Docs](../README.md) › Reference › Data models

## Database schema

One SQLite file, `prana.db`, defined in
`core/database/src/commonMain/sqldelight/com/shivavashi/prana/database/`.

```mermaid
erDiagram
    japaCountEntity ||--o{ groupMemberEntity : "member of"
    japaGroupEntity ||--o{ groupMemberEntity : "has"
    japaCountEntity ||--o{ dailyCountEntity : "per day"
    sankalpaEntity ||--|{ sankalpaActionEntity : "every day"
    sankalpaEntity ||--o{ sankalpaTickEntity : "ticked"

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
    counterSettingsEntity {
        INTEGER id PK "always 0"
        TEXT defaultView
        INTEGER sound
        INTEGER haptics
        TEXT sortField
        INTEGER sortDescending
        TEXT themeMode
        INTEGER keepScreenOn
        INTEGER volumeKeys
        INTEGER showShortcuts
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
        INTEGER lengthDays "1 to 365"
        TEXT startDay "yyyy-MM-dd local"
        INTEGER restartOnMiss
        TEXT status "ACTIVE, COMPLETED, ENDED"
        TEXT closedDay "null while active"
        INTEGER keptDays "0 while active"
        INTEGER missedDays "0 while active"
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
        INTEGER carried "japa of deleted counts from a restored backup"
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

`reminderEntity` belongs to the phone, so a backup never holds it. A restore changes only
`vowId`: it is cleared when the restored sankalpa with that id isn't the one the reminder was for.

`breathEntity` holds what was last chosen on the Breathe page and has no row before the first
choice. A backup holds it. Restoring a file without it leaves the phone's own choices.

`lastCountedEntity` is for Home's **Last count** shortcut and has no row before the first tap. Undoing, typing a
total or resetting doesn't change it. `selectLastCounted` finds nothing once that count is deleted or locked.
A backup holds the id `selectLastCounted` finds. A restore of a file without one clears it, because the old id can
be another count in the file.

`shortcutsEntity` holds the ids of Home's shortcuts, in order. Without a row Home has the ones marked `isDefault`; an
empty text means the user wants none. An id is either fixed, such as `silence.insights` or `breathe:OM`, or a
`ShortcutTarget` with the row's own id, such as `count:7`. Ids never change, and one that nothing offers (any more) is
not shown, so new pages need no migration. A backup holds them. Restoring a file without them keeps the phone's own,
except those with a `ShortcutTarget`, because an id can be another count in the file; if none are left, the defaults come
back. Shortcuts to counts, groups or sankalpas that aren't in the file are left out.

The widget's buttons are not in the database. `WidgetChoices` keeps them in the `widget_shortcuts` preferences: for each
widget id the `Shortcut` names in the user's order, with a space between them, and `HOME_SHORTCUTS` at the end if it shows
Home's shortcuts. A section that the widget leaves out because Home's shortcuts already open it stays in the choice. A choice saved before there was an order is a set, which it still reads, in the order of Home.

A backup holds the choices of the placed widgets, in the order of their ids but without them, because ids differ between
phones. `AndroidWidgetButtonsRepository` gives them, in that order, to the widgets placed at the restore; widgets beyond
them keep their own. An app can't place widgets, so what is left over waits under the key `restored`, one choice on each
line, until the user adds a widget. That widget keeps it from its first update on. The next restore that has widgets
replaces what is left. A file without widgets changes nothing here. A backup doesn't hold what is still waiting.

`WidgetHomeShortcuts` keeps the id, icon name and name of those shortcuts in the
`widget_home_shortcuts` preferences, only while a widget shows them.

There are no SQL foreign keys. Memberships and daily rows outlive a deleted count
on purpose, so Undo restores them; reads join against existing counts.

### Rules enforced in SQL

| Rule | Query |
| --- | --- |
| `done` never below zero | `adjust`, `setDone` use `max(0, …)` |
| Locked counts don't change | `adjust`, `setDone` have `WHERE completedAt IS NULL` |
| Lock counts at goal | `completeReached` sets `completedAt` where `done >= goal` |
| A goal above `done`, or none, unlocks | `updateCountSettings` clears `completedAt` unless `done >= goal` |
| Group reset unlocks | `resetCountsOfGroup` sets `done = 0` and `completedAt = NULL` |
| Daily history | `ensureDaily` + `addDaily` record net change per local day, in the time zone current at the write; an edit of the number is a correction and is recorded too, down to 0; `reset` and `undoReset` aren't |
| A closed vow never changes | `closeVow`, `tick` and `untick` change only a vow with status `ACTIVE` |
| One open silence | `startSession` does nothing while a session has no form; `endSession` sets the length once |
| Taps count only during a silence | `addTap` changes only a session that is still running, `CountThoughtUseCase` stops at 9,999 |
| One count's history | `dailyForCount` returns its rows in day order |
| One settings row | `upsertSettings` writes `id = 0` |

Count insights work these out from the daily rows and store nothing. A day is
active when its net amount is above 0. A streak is active days in a row; the
current one still stands while today has nothing but yesterday did. Days after
today, possible after travelling west, count like any other. Days before daily
recording began are only in `done`.

`lotusEntity` has no row until the pond is shown, its total is edited or a backup is restored;
`carried` is 0 or what the file brought. See [Growing the lotus](../architecture/06-runtime-view.md#growing-the-lotus).

## Domain models (`:core:model`)

```mermaid
classDiagram
    class Count {
        Long id
        String title
        Int done
        Int? goal
        Instant startedAt
        CounterViewMode? view
        Boolean? sound
        Boolean? haptics
        Instant? completedAt
        isCompleted() Boolean
        isGoalReached() Boolean
        progress() Float
        remaining() Int?
        malas() Int
        beads() Int
    }
    class CountChange {
        Int before
        Int after
        Int? goal
        completesMala(id, groups) Boolean
        completesQuarter(id, groups) Boolean
    }
    class CountGroup {
        Long id
        String name
        String? description
        Int target
        LocalDate? targetDate
        Instant createdAt
    }
    class GroupProgress {
        CountGroup group
        List~Count~ counts
        Int done
        Int? daysLeft
        isCompleted() Boolean
        isEnded() Boolean
        remaining() Int
        dailyPace() Int?
    }
    class CounterSettings {
        CounterViewMode defaultView
        Boolean sound
        Boolean haptics
        SortOption sort
        ThemeMode theme
        Boolean keepScreenOn
        Boolean volumeKeys
        Boolean showShortcuts
    }
    class Reminder {
        Long id
        Boolean isOn
        LocalTime time
        Set~DayOfWeek~ days
        Long? vowId
        ReminderRepeat? repeat
    }
    class Vow {
        Long id
        String name
        String intention
        List~String~ actions
        Int lengthDays
        LocalDate startDay
        Boolean restartOnMiss
        VowStatus status
        LocalDate? closedDay
        Int keptDays
        Int missedDays
        Map~LocalDate, Set~Int~~ done
    }
    GroupProgress --> CountGroup
    GroupProgress --> "*" Count
    Count ..> CounterSettings : null overrides fall back to
```

| Enum | Values |
| --- | --- |
| `CounterViewMode` | `BIG_PLUS`, `BIG_MINUS`, `CLASSIC` |
| `SortField` | `COUNT`, `STARTED`, `TITLE` (ties: newest first) |
| `ThemeMode` | `SYSTEM`, `LIGHT`, `DARK` |
| `VowStatus` | `ACTIVE`, `COMPLETED` (at least one day kept), `ENDED` |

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
| `format`, `version` | `"prana-backup"`, `9` |
| `createdAt` | Epoch ms |
| `counts` | `id`, `title`, `done`, `goal`, `startedAt`, `view`, `sound`, `haptics`, `completedAt` |
| `groups` | `id`, `name`, `description`, `target`, `targetDate`, `createdAt` |
| `members` | `groupId`, `countId` |
| `daily` | `countId`, `day` (`yyyy-MM-dd`), `amount` (net, can be negative) |
| `settings` | `defaultView`, `sound`, `haptics`, `sortField`, `sortDescending`, `theme`, `keepScreenOn`, `volumeKeys`, `showShortcuts` |
| `vows` | `id`, `name`, `intention`, `actions` (texts), `lengthDays`, `startDay`, `restartOnMiss`, `status`, `closedDay`, `keptDays`, `missedDays`, `done` (each a `day` and its ticked `actions`, as positions from 0) |
| `lotusCarried` | Japa of deleted counts, for the lotus pond (can be negative) |
| `lotusAdded` | What the user added to the pond by editing its total (can be negative) |
| `silence` | Saved sessions: `id`, `startedAt`, `day`, `plannedSeconds`, `actualSeconds`, `thoughts`, `attempts`, `note`, `taps` (seconds from the start) |
| `breath` | Last choices on the Breathe page: `pattern`, `boxSeconds`, `omSeconds`, `minutes`; or `null` |
| `lastCountedId` | The count last counted on, or `null` |
| `shortcuts` | The ids of Home's shortcuts, in order, or `null` if none were ever chosen |
| `widgets` | One for each placed widget, 100 at most: `sections` (the names of `Shortcut` in `:feature:widget`, in order) and `homeShortcuts` (whether it shows Home's shortcuts) |

`vows` and `lotusCarried` came with version 2; without them there are no vows and the total is 0. `lotusAdded` came with version 3; without it
nothing was added. `silence` came with version 5; without it there are no sessions. `breath` and
`lastCountedId` came with version 6 and are `null` without it, like `shortcuts` before version 7. `widgets` came with
version 8; without it, as with an empty list, the phone's widgets stay as they are. An open session
is never in the file. Its `taps` may be missing (older files). Up to version 3 a vow was an amount of japa of a count or group
(`BackupJapaVow`); reading one turns it into a single action such as "108 japa" and ticks the
days on which that was reached, like migration `14.sqm`. Up to version 8 each group also had `collapsed` and each membership
`baseline` (`BackupCollapsibleGroup`). Those files must have them, and they are left out when reading, like migration
`21.sqm`: the app always wrote `baseline` as 0, and a group counts the whole total even if an edited file has another number.
A negative one is refused. `keepScreenOn`, `volumeKeys` and `showShortcuts` may be missing (older files); they then default to
`true`, `false` and `true`. Times are epoch ms; optional values are `null`. Ids are kept, so links stay
intact. Reminders are **not** included, and
neither are memberships or daily rows of deleted counts. What the pond last showed isn't
included either.

A file is rejected, and nothing changes, if it is too large, isn't valid UTF-8
JSON with exactly these keys (apart from the optional ones), has a higher `version`, repeats an id, membership
or count's day, points at a missing count or group, has a widget that would show nothing or a section twice, or holds a vow, a silence or Breathe choices with impossible terms, an unknown enum
name, a bad date, a negative number (except `amount`) or a text over 10,000
characters. A group's target date outside the years 1 to 9999, which older versions took from a link, is left out
instead. Restore then replaces every table except `reminderEntity` in one transaction; `breathEntity` only
if the file has `breath`. The widgets' buttons are outside the database, so they follow after the transaction; if only
they fail, that is logged and the restore still succeeds.

A section name that this version doesn't know is kept, like an unknown shortcut id, but not shown. A widget with only
such names shows the default buttons. The names of `Shortcut` can never change, because files hold them.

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

The limits are those of the group dialog (`MAX_GROUP_NAME`, `MAX_GROUP_DESCRIPTION` and `MAX_GROUP_TARGET` in
`CountGroup.kt`), and `docs/g.html` shows the same. A longer name or description is cut, so links made by older versions,
which took 200 characters, still work. Groups already saved with a longer description, and backups of them, keep it.

`parse` finds a link anywhere in pasted text, so a whole shared message works.
