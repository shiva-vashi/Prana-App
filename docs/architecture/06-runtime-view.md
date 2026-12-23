---
title: 6. Runtime view
last_updated: 2026-12-23
---

# 6. Runtime view

[Docs](../README.md) › Architecture › Runtime view

## Tap to count

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant UI as CounterScreen
    participant VM as CounterViewModel
    participant UC as AdjustCountUseCase
    participant Repo as CountsRepositoryImpl
    participant DB as SQLite

    User->>UI: Tap (or volume key, if enabled; a gesture with eyes closed)
    UI->>UI: Click sound / haptic (if enabled)
    UI->>VM: onIntent(Increment)
    VM->>UC: invoke(id, +1)
    UC->>Repo: adjust(id, 1)
    Repo->>DB: BEGIN; adjust (only if not completed); add the change to today's daily row; COMMIT
    DB-->>Repo: Query change notifies Flow
    Repo-->>VM: Outcome.Success(CountChange: before, after, goal)
    VM->>VM: completesMala / completesQuarter → malaPulses / quarterPulses
    DB-->>VM: ObserveCountDetailUseCase emits a new CountDetail
    VM-->>UI: new CounterState
    Note over Repo,DB: Exceptions become Outcome.Failure(AppError.Storage)
```

### Vibrations while counting

`CountingPulses` plays them for both the normal counter and eyes-closed counting.
Every tap has its click; on top of that, one tap gets at most one of these, the
first that applies:

| Milestone | Decided by | Vibration |
| --- | --- | --- |
| Goal reached, or a group completed | The screen, from `CounterState` | Pattern |
| Mala completed (108) | `CountChange.completesMala` → `malaPulses` | Long pulse |
| Quarter of a mala (27, 54, 81), only with eyes closed | `CountChange.completesQuarter` → `quarterPulses` | Short, strong pulse |

Mala and quarter pulses need counting up: an edit, an undo or a reset never plays them. They are decided from what the
tap itself changed, read in the transaction that saved it, so an edit or a reset made right after the tap doesn't take
its vibration away.

### Correcting, resetting and undoing

An edit of the number is a correction: the difference goes into today's japa, so typing 0 after a mistake takes the
mistake out of the history and the pond. A reset starts the count again; the japa was done, so the history keeps it.
Its snackbar offers **Undo**, on the list, a group's page and the counter. Undo adds back what the reset took, on top of
what was counted since, and records nothing. It is offered only once the reset is saved. A group's reset has no Undo.

Nothing vibrates for what changed while the page was closed. `CounterState.visits` grows when the page starts reading
again, and `CountingPulses` then compares with nothing from before.

### Changing the count's groups

The counter page has two ViewModels, and `CounterHost` connects both to `CounterScreen`. `CounterViewModel` has every
dialog, because the volume keys count only while none is open. `CountGroupsViewModel` saves. When the user saves, the screen
first sends `DismissDialog` to the one and then the change to the other. If either fails to save, the same snackbar says
so, once for both. The groups reach the page with the count, in `CountDetail`.

### Eyes-closed counting

`CounterState.isEyesClosed` swaps the counter for `EyesClosedCounter`, on the same
page and ViewModel, so it survives a rotation. It ends on a hold, on system back, or by
itself when the count can no longer be counted: locked, deleted (the page
closes too), or Big Minus without a goal. Reaching the goal doesn't end it, because
a count locks only back on the list.

One gesture per touch, decided when the finger lifts:

| Touch | Result |
| --- | --- |
| Moves up to 24 dp | Adds one |
| Moves at least 64 dp left, and more sideways than up or down | Undoes one; nothing at 0 |
| Stays put for 0.8 s | Leaves, without waiting for the finger to lift |
| Anything else, or taken over by the system | Nothing |

Screen readers handle touches themselves, so the same three are also semantics
actions, on a node that says the total.

## Keeping a sankalpa

A vow stores its terms and what the user ticked, not its progress. `vowProgress(vow, today)`
works that out from the ticks. It has nothing to do with japa counts.

```mermaid
flowchart TD
    A([Each day from the first]) --> B{Every action ticked?}
    B -- Yes --> K[Kept]
    B -- No --> C{Day over?}
    C -- No --> P([Today: still open])
    C -- Yes --> D{Restart rule?}
    D -- No --> M[Missed, goes on]
    D -- Yes --> R[Back to day 1 on the next day]
    K --> E{All days settled?}
    M --> E
    E -- Yes --> F([Finished])
```

Today and yesterday can be ticked and unticked (`VowProgress.openDays`). A missed yesterday
counts as missed, and restarts the vow under the restart rule, but ticking it late puts that
right, because progress is always worked out afresh. `SetVowActionDoneUseCase` ignores any
other day.

`SettleVowsUseCase` runs whenever the Sankalpa page comes to the front. It saves a finished
vow's result as `COMPLETED`, or `ENDED` if no day was kept, and a closed vow never changes
again. It waits while a missed day can still be ticked (`isSettled`), and it doesn't run right
after the last tick, so a slip of the finger can be undone.

- **Time zones:** today is the phone's current day. After travelling west a day can come
  twice, so it can still be kept; a day skipped by travelling east is missed, unless it is
  ticked the next day.
- **A page left open past midnight:** it moves on to the new day by itself (`CurrentDay`). A tick counts for the day
  the page showed.

## Growing the lotus

`recordedJapa` adds up every row of `dailyCountEntity`, whether or not its count still
exists, and the `carried` total. With `added`, the user's edit, that is the pond's total.
`LotusGrowth` turns it into flowers for each `PondSection`: one per 108, 10,800, 1,080,000
and 108,000,000 japa. A colour shows its flowers modulo 100, so they are gone when the next one
gets a flower; violet, the last, never clears. The rest of the division is the growing bud.

Lamps are the vows with status `COMPLETED`; the pond settles finished vows too, so a
lamp doesn't wait for a visit to the Sankalpa page.

`seen` is the total the pond showed last. If there is more japa now, `pondFrame` gives
what each colour shows at every moment on the way from `seen` to the total: buds grow and new
flowers find their places, or, if a colour reached 100, its flowers gather at the next one's
growing flower. Only the highest colour that filled is shown clearing. `seen` is saved when the animation
is over or skipped, so leaving half-way shows it again. Less japa is never animated.

`PondPlaces` has a place for each of the 396 flowers there can be, the same every time: they
start at random (with a fixed seed), push each other apart, and are then dealt to the four
colours in turn, from the middle of the pond outward, each to the place with the most room.
So any number of flowers, of all colours or of one, looks scattered, and none cover each other.
The cards only hide the other colours; no flower moves.

A growing flower's leaf is larger while its colour has fewer than 30 flowers, and the ring
around it is the flower's progress. `PondClock` moves the rest, about 30
times a second: the light on the bottom, the floating leaves, the lamps' flames, the koi and the ripples.
`PondBottom` lays 40 small pictures of light over the one of the stones, 8 a second, each fading
into the next, and starts again (`lightAt`). Every ripple pushes that light outward in one broad wave (`pushLight`). A `Ripple`
starts where you touch (the latest 8 are kept) and every 7 seconds somewhere by itself. Once in
every 20 seconds, at a random moment, one with its center far outside rolls over the pond as a
long, almost straight wave (`swellAt`). A `Ripple` is a
group of waves whose height depends on the distance and age, which gives both its light and shadow
and its push on what floats. Each `Koi` swims to one random place after another, half of
them clumps of `Weed`, where it slows down. A young ripple from a touch startles it when it gets
close, and it flees to the nearest other clump. The clock stops while the app is in the
background, and with Reduce Motion it never starts.

"Edit total" saves `added` = the typed total − `recordedJapa`, so japa done later still counts.

A backup leaves out the days of deleted counts, so it also holds
`lotusCarried` = `recordedJapa` − the days in the file, and `lotusAdded`. A restore replaces the
days and both numbers, so the total is the same after it, however often it is repeated. It
forgets `seen`: the pond then shows its total without an animation.

## Breath session

The length is 0.1 to 60 minutes, rounded up to a whole breath. Each side of a box
breath is 2 to 20 seconds, 4 at first. An Om is an in-breath of 4 seconds and three
phases on one out-breath, A, U and M, each twice as long as the one before. Together
they last 7, 14, 21, 28 or 35 seconds, 14 at first. A rest of 4 seconds follows before the next breath.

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

`BreathViewModel` ticks every 100 ms but never counts ticks: each one reads a
monotonic clock, and `BreathRhythm.momentAt(elapsed)` works out the phase, its
seconds and the circle's size from that. Late ticks and clock changes therefore
don't matter. Leaving the page ends the session; nothing about it is saved.

The rhythm, its seconds and the length are saved in `breathEntity` as they are chosen, and are
there the next time. While a typed number makes no sense, the last good one stays saved.

## A silence and its bell

```mermaid
stateDiagram-v2
    [*] --> Setup
    Setup --> Running: Start (saved with its start time)
    Running --> Ringing: Time is up
    Running --> Form: End early
    Ringing --> Form: Close, swipe the notification away, or after 1 minute
    Form --> Setup: Save or Discard
```

The open session is a row in `silenceEntity`, and what is left comes from its start time and
the phone's clock. So it survives the app being closed, and at most one is open.

A tap during the countdown adds its second to the row's `taps`, so none is lost if the app is closed.
The form starts with that number of thoughts until the user changes it. `ThoughtBeads` draws
`SilenceSession.tapsPerBead()`: the time sat, spread over 108 beads.

`SilenceHost` connects two ViewModels to the page. `SilenceViewModel` goes from the length to the end of the countdown.
`SilenceFormViewModel` follows the session that has ended and waits for its form, and saves or discards it. What was
typed is kept until one of these succeeds, so it survives a failure and the system closing the app, but not into the
next sitting. The errors of both are one message.

Two things can ring the bell, and the second one to try does nothing:

- `SilenceKeeper` runs in `App`, on whatever page the user is. It rings at the end, stops the
  bell when the session ends, and ends one that nobody closed.
- `SilenceAlarm.schedule` is for when the app isn't open. If it is opened more than a minute after
  the end, it goes straight to the form.

**Android** sets one alarm: exact if the user allowed "Alarms & reminders", else inexact and
possibly late. `SilenceAlarmReceiver` rings only if the session is still running. The sound is
an insistent notification with ringtone usage, so silent mode mutes it. The app vibrates by
itself with alarm usage, because silent mode would drop the notification's vibration. Without
the notification permission the app plays the sound itself, for a minute at most, and only while
Android lets it run. A restart or an app update drops the alarm, so `SilenceAlarmReceiver` sets it
again. Swiping the notification away ends the session, so the bell doesn't ring again when the app opens.

**iOS** hands a notification over at the start, with up to 30 seconds of sound. With the app
open iOS holds it back, and the app plays the bell and vibrates. Both follow the silent switch.

`silencePoints` and `silenceStats` in `:core:domain` are pure functions over the saved sessions.
A bar is a day in the 30-day view and a week in the others; an average is weighted by length.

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

## Completing counts

A count with a goal locks once `done >= goal` **and** the user returns to the list.
`CountListScreen` sends `CountListIntent.Shown`, which runs
`CompleteReachedCountsUseCase`. Locked counts reject `adjust` and `setDone` at the
SQL level (`WHERE completedAt IS NULL`). The lock goes away when the goal is raised above `done` or removed
(`updateCountSettings`), and when the count's group is reset.

## Reminders (Android)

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

`PranaApplication` starts `AndroidReminderController.keepInStep()` with the process. It follows the saved
reminders and sankalpas, so the Reminders page only saves, and a restored backup or an unticked action brings an alarm
back too. An alarm that can't be set is logged; the others are still set, and it is tried again with the next change.
`keepInStep` leaves an alarm that is
already right alone: Android may be holding it back, and setting it again would skip it.

A new process doesn't know its alarms, and Android can't be asked, so the time each was set for is kept in the
`reminder_alarms` preferences. If that was within the last hour, or is the second try after a failed read, the alarm
is set for that same time again, and the reminder comes late instead of not at all. An app update, a clock change and
allowing exact alarms do the same. A restart and a new time zone start afresh.

`nextReminder(now, reminder, zone)` is a pure function: the first moment after `now`
at one of its local times on one of its days. A time skipped when clocks go forward moves
later by the gap; a time that comes twice when they go back counts only once. A reminder missed
while the phone is off isn't made up.

The alarm is exact if the user allowed "Alarms & reminders"; the page has a button for it. Otherwise Android may delay
it by up to an hour to save battery. Allowing it sets every alarm again, and one that was being held back comes at once.
When the user takes it back, Android stops the app and drops its exact alarms, so no reminder comes until the app is
opened again.

`AppOnScreen` counts the app's visible activities. While there is one, a reminder that is due is left out, not shown
later. iOS does the same by itself.

A repeating reminder never passes midnight. `isPastItsHours` leaves it out when Android delivers
its last alarm more than 10 minutes after the end of its hours.

On iOS the notifications are handed over in advance. A reminder that comes once a day is a
repeating request (or one per chosen weekday). Repeating ones share what is left of the 64 that iOS
keeps, minus one for the bell of a silence; `IosReminderController` fills them up whenever the app opens.

## Importing a shared group

```mermaid
flowchart TD
    A([Link tapped or pasted]) --> B{Opened app via link?}
    B -- Yes --> C[Platform shell calls IncomingGroupLinks.offer]
    C --> C2[AppNavHost opens the Japa list]
    C2 --> D[CountListHost consumes it]
    B -- Pasted in New group dialog --> E[Dialog reads text]
    D --> F[OpenGroupLink intent → ReadGroupLinkUseCase]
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
`IncomingGroupLinks` is one instance in the Koin graph. On iOS a link can come before the view exists, so whichever
of `openGroupLink` and `MainViewController` runs first starts Koin.

## Opening a section from the widget

Each button of `ShortcutsWidget` starts `MainActivity` with an action of its own. `MainActivity` offers its
`WidgetTarget` to `IncomingShortcuts`, and `AppNavHost` goes there and consumes it. The new page is put right above
Home, so Back leads Home. If the Breathe page is open it stays below the new page instead, because its session would end with it; the
Breathe button then goes back to it. A silence goes on without its page.

A target is a section (`Shortcut`) or one of Home's shortcuts by its id (`HomeShortcut`). `ChosenShortcuts.routeOf` finds
what the id opens at that moment; if it is gone, the app just opens. A rhythm other than that of the open Breathe page
goes above it.

A widget shows Home's shortcuts only if the user ticks them, because they can hold the user's own words. While one does,
`PranaApplication` follows them for as long as the process lives (`followHomeShortcuts`), keeps a copy with the names in
the app's language in `WidgetHomeShortcuts`, and draws the widgets again when it changes. Android can ask for a widget at
any time, and the copy is there without waiting for the database. After an error it follows them again a little later. It is emptied when no widget shows them any more.
Turning the row off in Settings hides it on Home only. A widget that has nothing else and finds no shortcuts shows
the default sections.

A chosen section is left out while one of Home's shortcuts on the widget opens the same page (`Shortcut.homeShortcutId`).
Breathe never is, because each of its shortcuts opens one rhythm. The saved choice stays as it is, so the section comes
back when the shortcut leaves Home. `WidgetSettingsActivity` marks such sections as soon as Home's shortcuts are ticked.
The copy is still empty then, so it reads them from `HomeShortcutsSource`, which `PranaApplication` binds.

The widget has no regular updates. It is drawn again when its buttons are chosen, when it is resized, when the language
changes and when the app opens, because the launcher doesn't know a language chosen for Prana alone.

`widgetGrid` divides the buttons over rows for the size of the widget: Home's shortcuts first, then the sections. It takes
the roomiest look that fits every button, down to the icon alone, with the name for screen readers. Of the rows with that
look it takes those that leave a button the most room on its shorter side. A button stands alone below fuller rows only where
no more even split has room for the names. The launcher tells the sizes it gives the widget, usually one upright and one on
its side, and `ShortcutsWidget` gives it views for each, at most 16. So turning the phone needs no new drawing. A launcher
that tells only a range of sizes gets views for its two ends, and one that tells nothing gets views for 3 by 1 cells.

A new widget starts with Japa, Breathe and Silence. The launcher opens `WidgetSettingsActivity` when the user edits the
widget. It closes at once for an id that isn't one of Prana's placed widgets, and changes nothing until Save. The choice,
with the order of the sections, is kept for each widget id, removed with the widget, and moved to the new ids when
Android restores the phone. A backup file holds the choices too. Restoring one gives them to the placed widgets and draws
those again; the rest goes to the next widgets the user adds, in `onUpdate` or, if the launcher opens it first, in
`WidgetSettingsActivity`. See [the data models](../reference/data-models.md#database-schema).

## Reporting a crash

`PranaApplication` and `MainViewController` call `CrashReports.recordCrashes()` once Koin has started. On an uncaught
exception it writes the report to the cache folder, then lets the system close the app as always. The report holds class
names and places in the code; exception messages are left out, because they can hold the user's words. A newer report
replaces an older one.

At the next start `CrashReportQuestion` in `AppNavHost` asks once whether to send it. Send opens a draft in the email app
with that same file attached through a `FileProvider`, or the share menu. The report stays under **More → Send crash
report** until the user deletes it. A file that can't be read or written, as on a full phone, is only logged. Not caught: crashes in native code, freezes, and a crash before Koin has started.

## Creating a count inside a group

`CountsRepository.create` writes the count and its membership in one transaction. If either fails, neither is
saved, and the page says that it couldn't save.

## Group progress

`ObserveGroupProgressUseCase` combines groups, memberships and counts into
`GroupProgress`. A group's `done` is the sum of its counts' totals; `daysLeft` and
`dailyPace` come from the target date and today. Groups that are complete or past
their date move to the Completed section.

Today comes from `CurrentDay.day`, a flow, so these figures move on without any change in the database. So do the
insights, the sankalpas and the Reminders page. `App` runs
`CurrentDay.follow` while it is in front: it reads the date when the user returns, and again at each midnight.
