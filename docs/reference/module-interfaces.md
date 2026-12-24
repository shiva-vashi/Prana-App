---
title: Module interfaces
last_updated: 2026-12-23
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

sealed interface AppError {
    val cause: Throwable?

    data class Storage(override val cause: Throwable? = null) : AppError
}
```

Usage:

```kotlin
val outcome = renameCount(id, "Gayatri 108")
if (outcome is Outcome.Failure) _state.update { it.copy(error = outcome.error.toUiError()) }
```

## `CountsRepository` (`:core:domain`)

| Method | Returns | Notes |
| --- | --- | --- |
| `observeCounts()` | `Flow<List<Count>>` | Unsorted |
| `observeCount(id)` | `Flow<Count?>` | Null once deleted |
| `observeDailyTotals(countId)` | `Flow<List<DayTotal>>` | One count, oldest first |
| `observeLastCounted()` | `Flow<Count?>` | The count last added to; null once deleted or locked |
| `observeTotalOf(day)` | `Flow<Long>` | Net japa of one day, all counts, deleted ones included |
| `create(title, goal, groupId = null)` | `Outcome<Long>` | New id; starts at 0. With `groupId` it joins that group in the same transaction, so a failure leaves neither |
| `rename(id, title)` | `Outcome<Unit>` | |
| `adjust(id, delta)` | `Outcome<CountChange?>` | Clamped at 0; records daily total. Returns done before and after and the goal at that moment, the same done twice for a locked count, null without the count |
| `setDone(id, done)` | `Outcome<Unit>` | A correction. Clamped at 0; records the difference in the daily total |
| `reset(id)` | `Outcome<Unit>` | Sets 0; the daily total keeps the japa |
| `undoReset(id, done)` | `Outcome<Unit>` | Adds back what `reset` took; the daily total doesn't change |
| `updateCountSettings(id, settings: CountSettings)` | `Outcome<Unit>` | Replaces goal, view, sound and haptics; null = no goal, or use the default. Unlocks a count that is below its new goal |
| `completeReached()` | `Outcome<Unit>` | Locks counts at their goal |
| `delete(id)` / `restore(count)` | `Outcome<Unit>` | Restore powers Undo |

## `SettingsRepository` (`:core:domain`)

The settings for the whole app (`CounterSettings`): theme, sound, haptics, the list's sort and the defaults for each count.

| Method | Returns | Notes |
| --- | --- | --- |
| `observe()` | `Flow<CounterSettings>` | Defaults if no row yet |
| `update(change)` | `Outcome<Unit>` | Applies `change` to the stored settings, in the order of the calls |

## `ShortcutsRepository` (`:core:domain`)

| Method | Returns | Notes |
| --- | --- | --- |
| `observe()` | `Flow<List<String>?>` | The ids of Home's shortcuts, in order; null before the first choice |
| `update(change)` | `Outcome<Unit>` | Applies `change` to the stored ids, in the order of the calls |

## `GroupsRepository` (`:core:domain`)

| Method | Returns | Notes |
| --- | --- | --- |
| `observeGroups()` | `Flow<List<CountGroup>>` | |
| `observeMembers()` | `Flow<List<GroupMember>>` | Only existing counts |
| `observeDailyTotals(groupId)` | `Flow<List<DayTotal>>` | Oldest first |
| `create(input: GroupInput)` | `Outcome<Long>` | Name, description, target, target date and the ids of its counts |
| `update(id, input: GroupInput)` | `Outcome<Unit>` | Syncs membership |
| `setGroupsForCount(countId, groupIds)` | `Outcome<Unit>` | |
| `reset(id)` | `Outcome<Unit>` | Sets every member count to 0 and unlocks finished ones |
| `delete(id, deleteCounts)` | `Outcome<Unit>` | Optionally deletes member counts |

## `BackupRepository` (`:core:domain`)

| Method | Returns | Notes |
| --- | --- | --- |
| `export()` | `Outcome<ByteArray>` | A backup of everything, read in one transaction |
| `read(bytes)` | `BackupReadResult` | `Ready(data)` or `Rejected(reason)`; changes nothing |
| `restore(data)` | `Outcome<Unit>` | Replaces all data in one transaction, then the widgets' buttons; if only those fail, it logs that and succeeds. Pass data from `read` |

`WidgetButtonsRepository` (`:core:domain`) reads and restores the buttons of the placed widgets: `placed()` and
`restore(saved)`. `:feature:widget` binds it for each platform; on iOS, which has no widgets, it does nothing.

`BackupScreen` (`:feature:backup`) picks files through `BackupFilePicker`:
the Storage Access Framework on Android, `UIDocumentPickerViewController` on iOS.

## `ReminderRepository` (`:core:domain`)

| Method | Returns | Notes |
| --- | --- | --- |
| `observe()` | `Flow<List<Reminder>>` | Earliest time first |
| `save(reminder)` | `Outcome<Long>` | Its id; id 0 adds one. Only stores it; the `ReminderController` follows what is saved |
| `delete(id)` | `Outcome<Unit>` | |

## `VowsRepository` (`:core:domain`)

| Method | Returns | Notes |
| --- | --- | --- |
| `observeVows()` | `Flow<List<Vow>>` | Newest first, closed ones included |
| `create(vow)` | `Outcome<Long>` | New id; always active |
| `setDone(id, day, position, isDone)` | `Outcome<Unit>` | Ticks or unticks one action of one day; does nothing if the vow is closed |
| `close(vow)` | `Outcome<Unit>` | Stores status and result; does nothing if closed already |
| `delete(id)` | `Outcome<Unit>` | |

## `LotusRepository` (`:core:domain`)

| Method | Returns | Notes |
| --- | --- | --- |
| `observeJapa()` | `Flow<PondJapa>` | `recorded` (all japa, deleted counts included; can be negative), `added` (the user's edit), `seen` (the total last shown, or null) and their `total` |
| `setTotal(total)` | `Outcome<Unit>` | Changes only `added`; null goes back to the recorded japa |
| `markSeen(total)` | `Outcome<Unit>` | The pond has shown its growth up to `total` |

## `BreathRepository` (`:core:domain`)

| Method | Returns | Notes |
| --- | --- | --- |
| `choices()` | `BreathChoices?` | What was last chosen for breathing; null before the first choice |
| `saveChoices(choices)` | `Outcome<Unit>` | Replaces the last choices |

## `SilenceRepository` (`:core:domain`)

| Method | Returns | Notes |
| --- | --- | --- |
| `observeSessions()` | `Flow<List<SilenceSession>>` | Newest first, the open one included |
| `start(startedAt, day, plannedSeconds)` | `Outcome<Unit>` | Does nothing while another session is open |
| `addTap(id, second)` | `Outcome<Unit>` | A thought during the countdown; does nothing once it is over |
| `end(id, actualSeconds)` | `Outcome<Unit>` | Stores how long it was; does nothing if it is over already |
| `save(id, thoughts, attempts, note)` | `Outcome<Unit>` | The form, first or edited |
| `delete(id)` | `Outcome<Unit>` | |

## Use cases (`:core:domain`)

| Counts | Groups |
| --- | --- |
| `ObserveCountUseCase`, `ObserveCountDetailUseCase`, `ObserveLastCountUseCase` | `ObserveCountListUseCase`, `ObserveGroupProgressUseCase` |
| `CreateCountUseCase`, `RenameCountUseCase` (trims) | `SaveGroupUseCase` (create or update) |
| `AdjustCountUseCase`, `SetDoneUseCase`, `ResetCountUseCase`, `UndoResetCountUseCase` | `SetGroupsForCountUseCase` |
| `UpdateCountSettingsUseCase` | `ReadGroupLinkUseCase` → `New`, `AlreadyExists`, `NotALink` |
| `CompleteReachedCountsUseCase`, `DeleteCountUseCase`, `RestoreCountUseCase` | `ResetGroupUseCase`, `DeleteGroupUseCase`, `ObserveGroupInsightsUseCase` |

`ObserveCountDetailUseCase(countId)` is a `CountDetail`, all that the counter page follows: the count (null once it is
deleted), the counter settings and every group's progress.

Settings: `ObserveCounterSettingsUseCase`, `UpdateCounterSettingsUseCase`.

Home: `ObserveTodayUseCase` (today's japa and the sankalpa actions left), `ObserveShortcutsUseCase`, `ChangeShortcutsUseCase`.

Time comes from four injected bindings of `domainModule`: `Clock`, `TimeZoneProvider` (the phone's
zone now, which can change while the app runs), `TodayProvider` (the date, asked once) and `CurrentDay`
(the date as a flow that moves on, for pages that stay open).

Counting: `AdjustCountUseCase` returns the `CountChange`. Its pure functions `completesMala(id, groups)` and
`completesQuarter(id, groups)`, in `:core:model`, say which milestone the tap reached.

Count insights: `ObserveCountInsightsUseCase` (the count and its days).
`countStats(days, today)` is the pure function behind the figures: `CountStats`
with today, current and longest streak, best day, average on active days and the
first active day.

Backup: `CreateBackupUseCase`, `ReadBackupUseCase`, `RestoreBackupUseCase`.

Reminders: `ObserveRemindersUseCase` (each with its sankalpa, and whether that is over or
kept today), `SaveReminderUseCase`, `DeleteReminderUseCase`, and the pure functions
`nextReminder(now, reminder, zone)` and `isPastItsHours(reminder, now, zone)`.

Vows: `ObserveVowsUseCase`, `CreateVowUseCase` (trims, leaves out empty actions),
`SetVowActionDoneUseCase` (only today and yesterday),
`SettleVowsUseCase` (saves finished ones), `EndVowUseCase`, `DeleteVowUseCase`. The
pure function `vowProgress` is in `:core:model`.

Lotus: `ObserveLotusUseCase` (a `Lotus`: its `LotusGrowth`, what was added and the total last seen),
`EditLotusTotalUseCase` (keeps the total within 0 to 1,000,000,000,000), `MarkLotusSeenUseCase`.

Breath: `GetBreathChoicesUseCase`, `SaveBreathChoicesUseCase`.

Silence: `ObserveSilenceUseCase`, `StartSilenceUseCase`, `CountThoughtUseCase` (a tap during
the countdown), `EndSilenceUseCase` (works out the time
really sat), `SaveSilenceUseCase` (the form, first or edited), `DeleteSilenceUseCase`, over
`SilenceRepository`. The pure functions `silencePoints(sessions, metric, range, today)` and
`silenceStats(sessions, today)` are behind the insights.

## Feature entry point (`:feature:counter`)

```kotlin
fun NavGraphBuilder.counterSection(
    navController: NavController,
    onOpenMore: () -> Unit = {},
    onBackFromList: (() -> Unit)? = null,
)
```

Routes: `CountListRoute` (the Japa page; `onBackFromList` gives it a back arrow),
`CounterRoute(countId)`, `GroupRoute(groupId)`, `GroupInsightsRoute(groupId)`,
`CountInsightsRoute(countId)`.

`GlobalSettingsFields(settings, showVolumeKeys, onChange)` draws the app-wide settings. The ⚙ dialog of the
Japa page uses it, and `AppNavHost` passes it to the Settings page.

## Feature entry point (`:feature:reminder`)

```kotlin
fun NavGraphBuilder.reminderSection(onBack: () -> Unit)
```

Route: `ReminderRoute`. The page needs a platform `ReminderController`:

```kotlin
interface ReminderController {
    suspend fun isAllowed(): Boolean
    fun isExact(): Boolean
    fun openExactSettings()
    val skipsKeptDays: Boolean
    val limitsRepeats: Boolean
}
```

Android binds `AndroidReminderController` in `PranaApplication` (`androidReminderModule`);
iOS binds `IosReminderController` in `MainViewController` (`iosReminderModule`).
Both have `keepInStep()`, which the same place starts: it follows the saved reminders while the app
runs, and nothing else sets them when they change.
`isAllowed()` and `isExact()` can change at any time in the phone's settings, so the page checks them
whenever it is shown.

## Feature entry point (`:feature:settings`)

```kotlin
fun NavGraphBuilder.settingsSection(
    navController: NavController,
    settingsFields: SettingsFields,
    onEditShortcuts: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenBackup: () -> Unit,
    hasCrashReport: @Composable () -> Boolean,
    onOpenCrashReport: () -> Unit,
    onBack: () -> Unit,
)
```

Routes: `MoreRoute`, `SettingsRoute`, `PrivacyRoute`, `AboutRoute` and `LicensesRoute`.
`settingsFields` are the fields on the Settings page, which saves each change at once.

## Feature entry point (`:feature:backup`)

```kotlin
fun NavGraphBuilder.backupSection(onBack: () -> Unit)
```

Route: `BackupRoute`.

## Feature entry point (`:feature:crash`)

```kotlin
fun CrashReports.recordCrashes()
@Composable fun CrashReportQuestion(supportEmail: String, onView: () -> Unit)
@Composable fun hasCrashReport(): Boolean
fun NavGraphBuilder.crashSection(supportEmail: String, onBack: () -> Unit)
```

Route: `CrashReportRoute`. Each platform's start calls `recordCrashes()`; `AppNavHost` shows the question.

## Entry points of the widget (`:feature:widget`)

`Intent.shortcut()` reads which `WidgetTarget` a widget button asks for: a section (`Shortcut`) or one of Home's
shortcuts (`HomeShortcut`). `IncomingShortcuts` hands it to `AppNavHost`, and
`ShortcutsWidget.refresh(context)` draws the widgets again. A button opens the app's launcher activity. The launcher
opens `WidgetSettingsActivity` with a widget id to choose that widget's buttons.
`ShortcutsWidget.followHomeShortcuts(context, shortcuts, logger)` keeps the widgets the same as Home; `PranaApplication` gives it
`ChosenShortcuts.observe()` from `:feature:shortcuts`. It binds the same flow as `HomeShortcutsSource`, which
`WidgetSettingsActivity` needs from Koin. `Shortcut.homeShortcutId` is the id of the shortcut on Home that opens the same
page as the section, or null; the widget doesn't show both.

To add a section, add it to `Shortcut`
in the order of Home's tiles, with its `homeShortcutId`, its icon and label in `ShortcutsWidget.kt` and its route in
`AppNavHost`. `AppNavigationTest` fails if a name or the order differs from Home, in any of the three languages,
if a `homeShortcutId` opens another page, or if a section's icon isn't that of its shortcut on Home.

## App start page (`:composeApp`)

`HomeRoute` is the start destination. `HomeScreen(tiles, shortcuts)` draws the
shortcuts above a grid; `AppNavHost` builds the tiles: Japa, Sankalpa, Breathe, Silence, Lotus and More. To add a section, add its route and
one `HomeTile`. A tile's `status`, such as today's japa, replaces its subtitle. `HomeViewModel` gets these from
`ObserveTodayUseCase` as a `Today`.

## Entry points of the shortcuts (`:feature:shortcuts`)

```kotlin
@Composable fun HomeShortcuts(onOpen: (AppShortcut) -> Unit, onEdit: () -> Unit)
fun NavGraphBuilder.shortcutsSection(onBack: () -> Unit)
```

Route: `EditShortcutsRoute`, which opens from More, or by touching and holding a shortcut on Home (`onEdit`). What can be chosen comes from every `ShortcutSource` (`:core:designsystem`) in Koin.
The page shows each `title` as a heading that opens and closes its group; all start closed:

```kotlin
interface ShortcutSource {
    val title: StringResource?                  // null: under "More"
    val order: Int
    fun observe(): Flow<List<AppShortcut>>      // id, icon, name and route
}
```

To offer a new page, add an `AppShortcut` to its feature's source, such as `SilenceShortcuts`. A new feature writes a
source and binds it: `singleOf(::MyShortcuts) bind ShortcutSource::class`. Home, the Edit page, the database and
backup files need no change. Only a new kind of the user's own things, with ids from the database, also needs a
`ShortcutTarget`, so that a restore drops shortcuts to deleted ones. `AppNavigationTest` fails for a page that is
neither offered nor left out on purpose, and for a shortcut whose `icon` is not one of `PageIcons`, because the widget
saves only the icon's name.

## Feature entry point (`:feature:breath`)

```kotlin
fun NavGraphBuilder.breathSection(onBack: () -> Unit)
```

Route: `BreathRoute(pattern)`, where `pattern` is the name of the rhythm to choose at first; null is the last one. `breathModule` binds a monotonic `TimeSource`; tests pass their own.

## Feature entry point (`:feature:sankalpa`)

```kotlin
fun NavGraphBuilder.sankalpaSection(onBack: () -> Unit, onNewVow: () -> Unit)
```

Routes: `SankalpaRoute(vowId)`, which scrolls to that vow (0 is none), and `NewVowRoute`.

## Feature entry point (`:feature:lotus`)

```kotlin
fun NavGraphBuilder.lotusSection(navController: NavController, onBack: () -> Unit)
```

Routes: `LotusRoute` (the pond) and `LotusSummaryRoute`. A section tapped in the summary goes back to the
pond through its `savedStateHandle`.

## Feature entry point (`:feature:silence`)

```kotlin
fun NavGraphBuilder.silenceSection(navController: NavController, onBack: () -> Unit)
```

Routes: `SilenceRoute` and `SilenceInsightsRoute`. `App` runs `SilenceKeeper.run()`. Both need a
platform `SilenceAlarm`:

```kotlin
interface SilenceAlarm {
    suspend fun isAllowed(): Boolean
    fun isExact(): Boolean
    fun openExactSettings()
    suspend fun schedule(at: Instant)
    suspend fun ring()
    suspend fun stop()
}
```

Android binds `AndroidSilenceAlarm` (`androidSilenceModule`), iOS `IosSilenceAlarm`
(`iosSilenceModule`).

## Shared UI pieces (`:core:designsystem`)

| Function | Does |
| --- | --- |
| `PranaIcons` | The icons on controls, such as `PranaIcons.Settings`. Draw them with Material's `Icon`, which gives them the colour of the text around them, and `contentDescription = null`: the control says its name. `Back` and `ChevronRight` turn around in right-to-left layouts |
| `PageIcons`, `TileIcons`, `PageIcon(icon, modifier)` | The colourful icons for the app's pages: `PageIcons` on Home's shortcuts, the widget, the More and Breathe pages and the buttons that open insights, `TileIcons` larger on Home's tiles. `PageIcon` draws one in its own colours; screen readers skip it. The widget saves their names, so a renamed icon shows as a star there until the app next starts |
| `PranaTheme` | The app's look: its greys, blue, green and red, text sizes and rounded corners, light and dark. `ColorTest` keeps text easy to read. The font is the phone's own |
| `PageTopBar(title, onBack, …)`, `LargePageTopBar(title, scroll, …)` | A page's top bar with its title in the middle, or, on a main page, large until the page scrolls |
| `RowGroup(rows, modifier)` | Rows in one rounded card with thin lines between them; a null row is left out |
| `PrimaryButton`, `SecondaryButton` | The main thing to do on a page, in blue, and something else, in grey |
| `ChoiceBar(options, selected, onSelect, …)` | A grey bar for one of a few choices |
| `PranaSwitch`, `Tick(isShown)`, `RoundCheck(isChecked)` | A green switch, the tick of the one chosen row, and the round check where any number can be chosen |
| `PranaTextField(value, onValueChange, label, …)` | A rounded grey text field, one line high unless it gets `minLines` |
| `ProgressBar(progress, modifier, color)` | A plain bar, 0..1 |
| `PranaDialog(title, onDismiss, confirm, others, content)` | A dialog whose `DialogAction` buttons are below a line: two next to each other, more below each other. "Cancel" is there unless `others` is given |
| `BackButton(onClick, modifier)` | The back arrow of a page's top bar, read out as "Back" |
| `ConfirmDialog(title, body, confirm, confirmTag, onConfirm, onDismiss, isDestructive = false)` | Asks before something that can't be taken back. It doesn't close itself |
| `PageScaffold(title, onBack, snackbar = null, isMain = false, content)` | A simple page: top bar with a back button, a large title when `isMain`, content below it, messages at the bottom |
| `SwitchRow(label, checked, tag, onChange)` | A setting that is on or off; the whole row is the switch, so screen readers say its label |
| `NumberField(value, onValueChange, label, …)` | A field for a number, with its error text |
| `MessageEffect(message, snackbar, onShown)` | Shows a message in the snackbar, then says that it is gone |
| `StatRow(label, value)` | One number of an insights page with its name; screen readers say both at once |
| `OrderList(items, onMove, modifier)` | A short list in a card to put in order, by dragging a row's handle or with its arrows. `onMove` gets an id and its new index; `withMoved` makes the new list |
| `formatCount`, `formatDays`, `formatDay`, `formatTime`, `formatClock` | "1,080", "12 days", "3 Nov 2026", "18:05" or "6:05 PM", and "4:05" |

## Phone controls for features (`:core:designsystem`, `device/`)

| Function | Does |
| --- | --- |
| `rememberHaptics()` | `Haptics`: `tick`, `shortPulse`, `longPulse`, `celebrate`. The caller checks the user's Haptics setting |
| `KeepScreenOn(enabled)` | Keeps the screen awake while it is on screen and enabled. With several, until the last one is gone |
| `rememberShareText()` | Opens the share sheet with a text |
| `rememberNotificationPermission(onAnswered)` | Asks for the notification permission, or opens its settings |
| `rememberReduceMotion()` | Whether the phone asks for less motion |

## User-facing errors (`:feature:counter`)

| `UiError` | Message |
| --- | --- |
| `Storage` | Couldn't save — please try again. |

The other features show the same message from a flag in their state, such as `hasError`.
