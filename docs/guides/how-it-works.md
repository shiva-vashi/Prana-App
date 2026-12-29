---
title: How it works
last_updated: 2026-12-29
---

# How it works

[Docs](../README.md) › How it works

What happens when the app runs, and the rules you can't easily see from the code.

## Tap to count

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant UI as CounterScreen
    participant VM as CounterViewModel
    participant UC as CountsUseCases
    participant Repo as CountsRepositoryImpl
    participant DB as SQLite

    User->>UI: Tap (or a gesture with eyes closed)
    UI->>UI: Click sound / haptic (if enabled)
    UI->>VM: onIntent(Increment)
    VM->>UC: adjust(id, 1)
    UC->>Repo: adjust(id, 1)
    Repo->>DB: BEGIN; adjust (only if not completed); add the change to today's daily row; COMMIT
    DB-->>Repo: Query change notifies Flow
    Repo-->>VM: Outcome.Success(CountChange: before, after, goal)
    VM->>VM: completesMala / completesQuarter → malaPulses / quarterPulses
    DB-->>VM: ObserveCountDetailUseCase emits a new CountDetail
    VM-->>UI: new CounterState
    Note over Repo,DB: Exceptions become Outcome.Failure(AppError.Storage)
```

- On top of the click, one tap gets at most one vibration, the first that applies: goal or group reached, mala
  completed (108), or with eyes closed a quarter of a mala. It is decided from the `CountChange` read in the
  transaction that saved the tap, so an edit, undo or reset never plays one.
- **An edit** of the number is a correction: the difference goes into today's japa. **A reset** keeps the japa in the
  history, and its Undo adds back what it took without recording anything, also when the count has locked since. A
  group's reset has no Undo.
- **Undo** is offered only once the delete or reset is saved, and for 10 seconds, so that it doesn't hold back the
  messages after it.
- **Eyes-closed counting** is a state of the same page and ViewModel (`CounterState.isEyesClosed`): tap adds one,
  swipe left undoes one, hold leaves. Screen readers get the same three as semantics actions. Locking the phone or
  leaving the app also ends it (`ON_STOP` in `CounterHost`), so the user comes back to the normal counter.
  Its button is at the top, away from the big +; `showEyesClosed` in the settings hides it on every counter.

## Completing counts

A count with a goal locks once `done >= goal` **and** the user leaves its counter. The pages it can lead back to, which are
the list, a group's page and Home, run `CountsUseCases.completeReached` each time they are shown. Locked counts reject changes at the SQL level, except the Undo of an earlier reset. A higher goal, no goal, or a reset of
the count's group unlocks it.

## Deleting and restoring a count

- Deleting copies the count to `deletedCountEntity`. Its memberships and days stay, so **Undo** and **Restore** (Japa insights →
  Deleted counts) both bring back all of it, under the same id. A group that was deleted meanwhile doesn't come back.
- **Japa insights** add up every row of `dailyCountEntity`, whatever became of the count. The total also has `carried`, the
  japa an older backup brought without its days. Japa from before daily recording began is only in its count's number.
- Counts deleted before schema version 25 have no name or goal left. They are listed as "Japa from" their first day, with
  the sum of their days, and get that text as their name when restored.

## Cleaning up data

**More → Clean up data** erases the ticked `CleanupPart`s in one transaction, in the order of the enum, so a failure
changes nothing. What stays keeps its numbers:

| Erased | What stays right, and how |
| --- | --- |
| Counts and groups, or deleted counts | Japa insights and the pond: the days are added up under `countId` 0 |
| Japa insights | The pond, whose `added` takes over the sum, and active sankalpas that count japa, whose days go to `sankalpaAmountEntity` |
| Lotus pond | Japa insights: `added` becomes the opposite of the recorded japa, so the total is 0 |

- The alarms of erased reminders go by themselves, because they follow the table.
- With the settings go Home's shortcuts, the Breathe choices, the widgets' buttons and the crash report. The last two are
  outside the database, so they follow after the transaction.
- Backup files, the language and permissions stay. The app can't reach a copy that Android put in the user's Google account.

## Group progress

`ObserveGroupProgressUseCase` combines groups, memberships and counts. A group's `done` is the sum of its counts' totals;
`daysLeft` and `dailyPace` come from the target date and today. Today is `CurrentDay.day`, a flow that moves on at
midnight and when the user returns to the app, so pages left open stay right.
A completed group doesn't say how early it was, because the day it reached its target isn't stored.

## Links and shortcuts

- A group link or a widget button waits in `IncomingGroupLinks` or `IncomingShortcuts` until the navigation takes it.
  Android hands the app its first link again when it is reopened from Recents, so `MainActivity` ignores that one.
- A shortcut opens its page above Home. The lotus summary then has no pond behind it, so a tapped colour opens the pond
  in its place, and Back leads to Home.

## Write and error handling

```mermaid
flowchart TD
    A([User intent]) --> B[ViewModel runWrite]
    B --> C[Use case]
    C --> D[Repository StorageAccess.catching on IO dispatcher]
    D --> E{Exception?}
    E -- No --> F[Outcome.Success]
    E -- Yes --> G[Logged; Outcome.Failure AppError.Storage]
    F --> H([Flow re-emits; UI updates])
    G --> I[toUiError → state.error]
    I --> J([Snackbar: Couldn't save — please try again.])
```

## Keeping a sankalpa

A vow stores its terms and the ticks, not its progress: `vowProgress(vow, today)` works that out each time.

```mermaid
flowchart TD
    A([Each turn from the first]) --> B{Every action ticked?}
    B -- Yes --> K[Kept]
    B -- No --> C{Turn over?}
    C -- No --> P([Still open])
    C -- Yes --> D{Restart rule?}
    D -- No --> M[Missed, goes on]
    D -- Yes --> R[Back to the first turn from the next day]
    K --> E{All turns settled?}
    M --> E
    E -- Yes --> F([Finished])
```

- A turn is the time in which a vow asks for its actions once. `VowRhythm` decides which days that is:

  | Rhythm | Turns | Length |
  | --- | --- | --- |
  | `Daily` | Each day | 1 to 365 days |
  | `Weekly` | Each chosen weekday; weeks begin on the weekday of the first day | 1 to 52 weeks |
  | `Monthly`, set day | That day of each month, or its last day if the month is shorter. The first is the next such day | 1 to 60 months |
  | `Monthly`, any day | Each calendar month; the first one from the first day on | 1 to 60 months |
  | `Once` | One, from the first day to the last | Up to 3,650 days |

- Only turns that today or yesterday belongs to can be ticked, so a turn can still be put right on the day after it.
  In a longer turn the ticks can be on different days, and unticking takes the action away from all of them.
- `Once` can have a `VowTarget`, a number to reach instead of actions, so `actions` is empty. The user adds to today and
  can correct today and yesterday (`sankalpaAmountEntity`). It is completed on the day the number was reached, and ended
  if it wasn't.
- A target without a `unit` (`countsJapa`) is all japa of the vow's days instead, over all counts. It is added up from
  `dailyCountEntity`, which changes with every tap of a counter. So it is read only while such a vow is active, and only
  from the first day of the earliest one. Closing the vow saves the japa of each day with it, so later corrections of a
  count don't change it.
- A vow can start on a later day. Until then it asks for nothing, and it can be removed but not ended: ending it would
  give it a last day before its first.
- An active vow can be edited (`Vow.editedTo`). Its progress is worked out again from the ticks, so `Vow.past` holds the
  results that new terms must not change:

  | Edit | What happens |
  | --- | --- |
  | Name, intention, words of an action, length | Only the terms change |
  | Actions added or removed, the restart rule | The turns that ended before today are kept as `marks`, and the rest goes on from `resumeDay`. Ticks of the open turn stay with their action |
  | Another rhythm or first day | It begins again. The result until now is added to `earlierKept` and `earlierMissed` |
  | A number to another number | The total stays. If it starts to count japa, that counts from today on; today's recorded japa (`VowsRepository.japaSince`) is then taken off what was added today, so it isn't counted twice |

  A vow under way keeps at least the turns up to today (`Vow.shortestLength`). A closed one never changes.
- Home and the first heading of Today count only the actions whose turn ends today. A vow's reminder is quiet on days
  that it doesn't ask for, and once a turn is kept.
- `VowUseCases.settle` runs when the Sankalpa page or the pond comes to the front. It saves a finished vow as
  `COMPLETED`, or `ENDED` if no turn was kept, once no missed one can still be ticked. A closed vow never changes again, except by Undo.
- The page has three tabs. **Today** lists the actions that are due today, those left first, then those that can wait,
  the numbers, and yesterday's actions behind a button. **Sankalpas** has a card per active vow and **History** one per closed vow; tapping a
  name opens its details. The open tab and cards aren't stored. A vow's shortcut shows it opened in Sankalpas, and
  without any vow there are no tabs.
- The form of a new one asks for the name, the intention, the actions and how often. The actions and how often are rows
  that open a page each (`ActionsPage` and `TermsPage`, in the same screen). Each row says what is chosen, or that
  something is missing. What is typed is kept however the page is left. `NewVowState.canBegin(today)` follows
  `CurrentDay`, so **Begin today** turns off when the last day passes while the form is open.
- Ending and removing are saved at once. `SankalpaState.undo` holds the vow as it was, and Undo writes it back with
  `VowsRepository.restore` under the same id, so its reminder and shortcut still belong to it. The chance ends with the
  message or when the page is left.
- Today is the phone's current day. A day skipped by travelling east is missed, unless it is ticked the next day.

## Growing the lotus

- The pond's total is `recordedJapa` (every row of `dailyCountEntity`, deleted counts included, plus `carried`) and
  `added`, the user's edit. "Edit total" changes only `added`, so later japa still counts.
- `LotusGrowth` turns the total into flowers: one per 108, 10,800, 1,080,000 and 108,000,000 japa. A colour shows its
  flowers modulo 100; violet, the last, never clears. Lamps are the vows with status `COMPLETED`.
- `seen` is the total the pond showed last. The growth since then is animated, and `seen` is saved only when that is over
  or skipped. Less japa is never animated.
- `PondPlaces` gives each of the 396 possible flowers a fixed place, so none cover each other.
- The pond's motion stops in the background, and never starts with Reduce Motion.
- A backup has the days of deleted counts too, and `carried` as `lotusCarried`, so the total is the same after a restore.
  A restore forgets `seen`.

## Breath session

```mermaid
stateDiagram-v2
    [*] --> Setup
    Setup --> Running: Start
    Running --> Paused: Pause, or the page is no longer visible
    Paused --> Running: Resume
    Running --> Finished: Length reached
    Running --> Setup: Stop
    Paused --> Setup: Stop
    Finished --> Setup: Done
```

`BreathViewModel` reads a monotonic clock on every tick, and `BreathRhythm.momentAt(elapsed)` works out the phase, so late
ticks and clock changes don't matter. The length is rounded up to a whole breath. Leaving the page ends the session;
only the choices are saved.

## A silence and its bell

```mermaid
stateDiagram-v2
    [*] --> Setup
    Setup --> Running: Start (saved with its start time)
    Running --> Ringing: Time is up
    Running --> Form: End early
    Ringing --> Form: Close, tap the notification or swipe it away, or after 1 minute
    Form --> Setup: Save or Discard
```

- The open session is a row in `silenceEntity`; what is left comes from its start time. So it survives the app being
  closed, and at most one is open. Each tapped thought is saved at once.
- Two things can ring the bell, and the second one to try does nothing: `SilenceKeeper`, which runs in `App` on any page,
  and `SilenceAlarm`, for when the app isn't open.
- **Android** sets one alarm: exact if the user allowed "Alarms & reminders", else possibly late. The sound follows silent
  mode; the app vibrates by itself with alarm usage. The alarm is set again after a restart or an app update.
- A tap on the bell's notification opens the silence page with its form. Android reports a swipe but not a tap, so
  `MainActivity` sends `SilenceAlarmReceiver` the same broadcast. The sitting is ended before the ringing: the opening app
  rings the bell of a sitting that is still open.
- **iOS** hands over a notification at the start, with up to 30 seconds of sound.

## Reminders

```mermaid
flowchart TD
    A([Reminder added or turned on]) --> B{Notifications allowed?}
    B -- No --> C[Ask for the permission]
    C --> D{Allowed now?}
    D -- No --> E([Saved as off; the page says how to allow it])
    B -- Yes --> F[Save it]
    D -- Yes --> F
    F --> R
    G[Its own alarm at nextReminder, exact if allowed] --> P[ReminderReceiver: set a spare alarm in 15 minutes, then read the reminder]
    P -- Can't be read --> Q([The spare alarm tries again])
    P --> H{Still on, and its sankalpa not over?}
    H -- No --> L([No alarm, until it is active again])
    H -- Yes --> M[Set its next alarm]
    M --> N{Today's actions of its sankalpa all ticked, past its hours, app on screen, or not allowed?}
    N -- No --> I([Show the notification])
    N -- Yes --> O([Leave this one out])
    J([Restart, app update, clock or zone change, exact alarms allowed, app process started]) --> K[For each reminder that is on and not over]
    K --> G
    R([Reminders or sankalpas change while the app runs]) --> S[keepInStep: set what is new or changed, remove what is over or gone]
    S --> G
```

- One reminder is open at a time. Its choices are a draft in `ReminderState` until Save or Cancel; leaving the page drops
  it. A new reminder and the switch are saved at once, and Undo adds a removed one again under a new id.
- The page only saves. `keepInStep()`, started with the process on both platforms, follows the saved reminders and
  sankalpas and sets the alarms. It leaves an alarm that is already right alone: Android may be holding it back, and
  setting it again would skip it.
- Android can't be asked which alarms are set, so their times are kept in the `reminder_alarms` preferences. One that was
  due within the last hour is set for the same time again, so it comes late instead of not at all.
- `nextReminder(now, reminder, zone)` is a pure function. A time skipped when clocks go forward moves later by the gap; one
  that comes twice counts once. A reminder missed while the phone is off isn't made up.
- Without exact alarms Android may delay a reminder by up to an hour. When the user takes that permission back, no
  reminder comes until the app is opened again.
- A repeating reminder never passes midnight, and is left out if it comes more than 10 minutes after its hours.
- **iOS** gets its notifications in advance and keeps 64 at most, one of them for the silence bell.
  `IosReminderController` fills them up whenever the app opens.

## Importing a shared group

```mermaid
flowchart TD
    A([Link tapped or pasted]) --> B{Opened app via link?}
    B -- Yes --> C[Platform shell calls IncomingGroupLinks.offer]
    C --> C2[AppNavHost opens the Japa list]
    C2 --> D[CountListHost consumes it]
    B -- Pasted in New group dialog --> E[Dialog reads text]
    D --> F[OpenGroupLink intent → GroupUseCases.readLink]
    F --> G{GroupShare.parse valid? name + target in range}
    G -- No --> H([Notice: That link isn't a Prana group])
    G -- Yes --> K{Group with same name exists?}
    K -- Yes --> L([Notice: Group already exists])
    K -- No --> M{User taps Add in the dialog?}
    M -- No --> N([Nothing is added])
    M -- Yes --> I[Create group with no counts]
    I --> J([Notice: Added group])
    E --> P[Fills the form, or says why it can't]
    P --> Q([Added when the user taps Save])
```

Any web page can open a `prana://group` link, so nothing is added before the user agrees.

## Opening a section from the widget

- A button starts `MainActivity`, which offers its `WidgetTarget` to `IncomingShortcuts`. `AppNavHost` opens the page right
  above Home. An open Breathe page stays below the new one, because its session would end with it. Home's shortcut to
  Breathe without a rhythm goes back to that page, as the section does.
- A widget shows Home's shortcuts only if the user ticks them, because they can hold the user's own words. A copy is
  kept in `WidgetHomeShortcuts` while one does, because Android can ask for the widget at any time.
- Home's shortcuts have one place in the order of the sections, and keep the order they have on Home.
- A section is left out while one of Home's shortcuts on the widget opens the same page. The saved choice stays.
- `widgetGrid` picks the roomiest look that fits every button for each size the launcher gives.
- Choices are kept for each widget id. A restored backup gives them to the placed widgets in order, and the rest to the
  next widgets the user adds; see [the widget's buttons](data-models.md#widget-buttons).

## Reporting a crash

`CrashReports.recordCrashes()` writes the last uncaught exception to the cache folder, then lets the system close the app.
The report holds class names and places in the code; exception messages are left out, because they can hold the
user's words. At the next start the app asks once whether to send it, through the email app or the share menu. Not
caught: native crashes, freezes, and a crash before Koin has started.
