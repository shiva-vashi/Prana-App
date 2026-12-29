# Changelog

All notable changes to Prana are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/) and the project uses
[Semantic Versioning](https://semver.org/). The App Release
workflow copies a version's section into its release notes.

## [Unreleased]

### Added
- **Japa insights:** a chart button at the top of the Japa page opens the insights of all japa together: total, today,
  streaks, best day, average and the daily chart. Counts you deleted are in it too. It can be a shortcut on Home.
- **Deleted counts can be restored**, from the end of Japa insights, with their number, goal, settings, groups and insights.
  They are kept until they are erased under Clean up data. Counts deleted before this version come back without their
  name and goal. Stored in the new `deletedCountEntity` (migration `24.sqm`, schema version 25) and in backup files, now
  version 13. Older files still restore; older versions of the app refuse the new ones.
- **Clean up data** (More) erases what you tick: counts and groups, deleted counts, Japa insights, sankalpas, silences, the
  lotus pond, reminders, settings and shortcuts, or everything. Each says how much there is and what stays. Nothing is
  ticked at first, and it asks once more before erasing for good.
- **Show eyes-closed button** (Settings, and the ⚙ on the Japa page), on at first: hides the button on every counter.
  Stored in a new `counterSettingsEntity` column (migration `22.sqm`, schema version 23) and in backup files, now
  version 10. Older files still restore.
- **Sankalpas that aren't daily.** A new one can be every day, on chosen days of the week, every month (on any day or a
  set date), or by a date:
  - By a date it is something to do once, or a number to reach, such as 700 verses. You add to the number yourself, or it
    counts all your japa by itself. It shows how much is left and how much that is a day.
  - The Today tab keeps what is due today on top. What can wait has its own list with the days left, and numbers have
    another. Home counts only what is due today, and a sankalpa's reminder is quiet on days that ask for nothing.
  - Any sankalpa can start on a later day. Until then its card has **Remove**, with Undo, and not **End early**.
  - The form says when the last day no longer goes with the first, such as when it passed while the form was open.
  - The form has the name, the intention, **Actions** and **How often?**. The last two have a page
    each, and their rows say what is chosen.
  - Stored in new `sankalpaEntity` columns and `sankalpaAmountEntity` (migration `23.sqm`, schema version 24), and in
    backup files, now version 12. Older files still restore, and the sankalpas you have stay daily.
- **Sankalpas can be edited:** the opened card of an active one has **Edit**, for everything it was made with.
  - What was kept and missed before today stays as it is, also with other actions or another restart rule. With those,
    yesterday can't be ticked any more.
  - Another rhythm or first day begins it again, and the card keeps the result from before. The form says so. A number keeps
    what there is of it, unless it becomes something else.
  - One under way can't be made to end before today. Completed and ended ones can't be edited.
  - Stored in new `sankalpaEntity` columns (migration `25.sqm`, schema version 26) and in backup files, now version 14.
    Older files still restore; older versions of the app refuse the new ones.
- **More shortcuts for Home:** Deleted counts, Clean up data, and Breathe with your last rhythm. A widget that shows Home's
  shortcuts leaves out its own Breathe button while that one is among them.
- **Undo** after a reminder is removed, and after a sankalpa is ended or removed. Those two no longer ask first.

### Changed
- **For developers:** the app's own functions are public instead of `private`, with the types they use. Test code keeps
  its private helpers. New tests for the pond's drawing, group insights, the backup file picker, the sankalpa texts and
  the Android modules bring line coverage to 99%. The build still fails below 90%.
- **For developers:** rules that were written in several places now have one each, with nothing changed for the user:
  writing and erasing a whole sankalpa, whether an edit begins it again, bringing back a deleted count, showing a failed
  save, and the app version and phone name. New tests hold them in place. Unused code is gone.
- **Edit shortcuts and Widget buttons** have the same layout: what you chose is on top, with a tick that takes it
  away, and everything you can add is below. Rows are put in order by dragging; the arrows are gone, and screen readers
  have "Move up" and "Move down" actions instead. The shortcuts page says how many of the five are chosen, and **Save**
  and **Cancel** stay at the bottom of the widget's page.
- **Widget:** Home's shortcuts can be moved among the other buttons; until now they always came first. Placed widgets keep
  their order. Backup files hold the place, in version 11; older files still restore.
- **Reminders page:** each reminder is one short row with its time, its days and a switch. Tapping it opens the choices,
  and **Save** or **Cancel** ends them; until now every tap was saved at once. A + at the top adds one, as on the Japa
  page. The note that reminders can be late shows only when one is on.
- **Sankalpa page:** three tabs. **Today** is one checklist for all your sankalpas, with what is left on top, and
  "Yesterday isn't finished" while a missed yesterday can still be ticked. **Sankalpas** has a row for each with its day;
  tapping it opens the intention, the actions, the days so far and **End early**. **History** has the completed and ended
  ones. A + at the top makes a new one. A shortcut to a sankalpa shows it opened.
- The button to count with eyes closed is now a closed eye at the top of the counter, next to the − (in Classic, in the
  corner). Under the big + it was easy to tap by mistake.
- A completed group says "Goal completed" without how many days early. That number was counted from today, so it shrank
  every day, and the day the target was reached isn't stored.
- Counting with eyes closed ends when the phone is locked or the app is left. You come back to the normal counter, with
  the same number, not to a black screen.
- Counting no longer adds up the whole japa history for sankalpas after every tap: only while an active one counts japa,
  and only from its first day.
- Testing: the smoke test has a new part, `Cleanup`, for Japa insights, restoring a deleted count and Clean up data.
- Testing: the smoke test has a new part, `Links`, for groups from shared links.
- Testing: the smoke test takes the permission for exact alarms away for `Reminders` and puts it back at the end. The part
  failed on an emulator where it was allowed.
- Testing: the smoke test has a new part, `Backups`, that restores two files kept in the repository: one with test data of
  every kind, and one that clears it. It no longer saves the emulator's own app data and puts it back.
- Testing: the smoke test adds the widget to the launcher itself when it is missing. It had to be added by hand.
- Testing: the smoke test ends with when it started and ended, and how long it took.
- **Screenshots:** all of `docs/screenshots/` are retaken with the current pages. The README has a row for sankalpas, with
  five new pictures: all of them, the form, how often, a number to reach, and the history.
- Google Play: the store text says that a sankalpa can be weekly, monthly, by a date or a number to reach, in all three
  languages.

### Fixed
- Tapping a colour in the lotus summary opens the pond also when a shortcut on Home or the widget opened the summary.
  It went back to Home.
- Reopening the app from Recents no longer repeats the group link or widget button it was first opened with.
- Percentages in a group's Insights are exact. Some were one too low, such as 52% for 53 of 100.
- **Undo** of a reset gives the number back also when the count has reached its goal and locked since. It did nothing.
- The **Undo** message goes away after 10 seconds. It stayed until it was tapped, and errors waited behind it unseen.
- **Undo** after a delete is offered only once the count is deleted, not when that failed.
- The chart in Insights keeps showing 60 days. After the 60th day it fell back to 31.
- A count's number and goal can have 8 digits, like a group's target. Editing a longer one than 7 digits cut it.
- **Silence:** tapping the bell's notification stops the vibration too, and opens the form. The phone vibrated for the rest
  of the minute, and the app could open on Home, without a button to stop it.
- A count that reached its goal locks however you leave its counter. Back on a group's page, or on Home from a shortcut
  or the widget, it stayed open until the Japa list was shown.
- A sankalpa that counts japa no longer shows its total doubled for a moment when it is completed or ended. A change to a
  sankalpa could be read half made, because its tables were read one by one.
- A group link is read also with punctuation right after it, such as a full stop or a bracket. It was refused, or lost
  its target date.
- A sankalpa edited to count your japa by itself no longer counts today's japa twice. That happened when its number already
  had today's japa in it, such as after changing it to another unit, or to a later first day, and back.
- The lotus pond no longer shows what is past its edge after the phone is turned while you look at it up close.
- The message that shares a group keeps the group's name as it is, also with `%2$s` in it. The link took its place.

## [1.1.0] - 2026-12-24

### Added
- **Undo for a reset:** after a count is reset to 0, a message offers to bring its number back, without counting it as
  new japa.
- **Home shows today:** the Japa tile shows today's japa and malas over all counts, and the Sankalpa tile the actions left
  today.
- **Shortcuts on Home** (new `:feature:shortcuts` module): a row of up to 5 small icons above the tiles. **More →
  Edit shortcuts**, or touching and holding a shortcut, chooses them, and puts them in order by dragging or
  with arrows, from every page of the app, each
  of your counts, groups and active sankalpas, and each breathing rhythm, such as Om or Box breath, which opens ready to start. At first they are the
  last count, the silence insights and the reminders. A shortcut goes away with its count, group or sankalpa. The last count is in `lastCountedEntity`
  (migration `18.sqm`, schema version 19), the choice in `shortcutsEntity` (migration `19.sqm`, schema version 20), and
  both are in backup files. **Settings → Shortcuts on Home** hides the row and keeps the choice (`showShortcuts`,
  migration `20.sqm`, schema version 21).
- **Home screen widget (Android):** buttons that open the sections you choose from Japa, Sankalpa, Breathe, Silence and
  Lotus. A new widget has Japa, Breathe and Silence; touch and hold it to change them and,
  by dragging or with arrows, their order. Each widget keeps its own choice.
  **Home's shortcuts**, off at first, puts the same shortcuts as on Home before the sections. They
  open the same pages and change with Home. A section whose page is already among them is not on the widget twice: the
  page to choose the buttons says "Already in Home's shortcuts" under it, and it comes back when that shortcut leaves
  Home. The names of your counts, groups and sankalpas can then be read on the
  phone's home screen. The widget can be resized: its buttons then form more or fewer rows
  and columns, and where there is no room for names it shows only the icons. It follows the phone's light or dark mode and is in the app's language.
  A tap never ends a silence or a breathing session.
- **Crash reports, sent only by you:** after a crash the app asks once whether to send a report. Sending opens the email
  app with the report attached (the share menu without an email app, and on iPhone). More → Send crash report shows it,
  sends it or deletes it. It holds the version, phone, time and place in the code, never error messages or anything
  entered. Crashes in native code and freezes are not caught. The privacy policy has a section about it.
- **Hindi and Telugu:** the whole app, with its dates and notifications, follows the phone's language. On Android 13
  or newer, Settings → Language chooses one for Prana alone. The privacy policy stays in English.
- Google Play: the store listing in Hindi and Telugu.
- **Silence** (a new Home tile, new `:feature:silence` module): choose 5, 10, 20 or any number of
  minutes from 0.1 (6 seconds) to 180, and sit quietly until a bell rings. Then a short form asks how many
  thoughts came, how many times you tried to regain calm, and for a note if you like.
  - Tap anywhere during the countdown when a thought comes. The form then starts with that
    number, which you can still change. A short pulse confirms each tap, if Haptics is on in
    Settings.
  - The form also shows your silence as a ring of 108 beads, clockwise from the top. The beads
    glow where thoughts came, more so where several did. Past sessions show it too.
  - The moments are stored with the session (migration `17.sqm`, schema version 18) and in
    backup files.
  - The countdown goes on while the phone is locked or the app is closed. Ending it early asks
    for the same form. A form that wasn't filled in waits for you.
  - The bell rings for a minute, or until you close it. On silent the phone only vibrates.
  - Insights show thoughts, attempts or minutes of silence over 30, 90 or 360 days. Thoughts
    and attempts are per 10 minutes, so long and short sessions compare fairly. Below are your
    streaks, the last 30 days against the 30 before, and every session, to edit or delete.
  - New Android permission `SCHEDULE_EXACT_ALARM`, so the bell can be on time while the phone is
    locked. On Android 14 and newer you allow it in the phone's settings; the page has a button
    for it. Without it the bell can be late then.
  - Stored in `silenceEntity` (migration `15.sqm`, schema version 16) and in backup files, now
    version 5. Older backups still restore; an older app refuses the new files.
- **Lotus pond** (a new Home tile, new `:feature:lotus` module): a pond with
  lotuses in four colours: red (108 japa), yellow (10,800), blue (1,080,000) and
  violet (108,000,000). A flower starts as a bud, which grows until half-way and opens
  from there. When there are 100 flowers of one colour, they gather and become one flower
  of the next. Every completed sankalpa lights a lamp in the middle of the pond.
  - The flowers of all colours are scattered over the pond, each always in the same place. The
    first ones are near the middle, and the pond fills outward.
  - The flowers, buds, leaves and the pebbles under the clear water are photos, the same
    in the light and the dark theme. The petals have the soft colours of real lotuses, paler
    towards their golden middle. A flower unfolds out of its bud.
  - Lotus leaves, fallen leaves and twigs float between the flowers, and moss
    grows on the stones.
  - Koi swim under the leaves and linger under swaying water grass and
    bushes of different shapes and colours. They dart away to
    hide there when you touch the water near them.
  - Touch the water and ripples spread from your finger, cross each other and rock the leaves.
    Now and then a drop falls by itself, and at random times a low wave rolls over all of the
    pond, from side to side or from top to bottom or back.
  - Each colour's growing flower has a large leaf, larger still while there are few flowers, and
    a ring around it fills up with every japa.
  - Leaves sway and lamps flicker. With "Remove animations" (Reduce Motion on
    iOS) all of it stands still, fish included, and there are no ripples.
  - The pond is larger than the screen: drag to look around, pinch to zoom in (up to 16 times)
    or out, double-tap to zoom in on a spot, or tap
    "Whole pond" to see all of it. Screen readers get "Zoom in" and "Zoom out" as actions.
  - Tap a colour's card to see only its flowers, and again, or "All flowers", to see all of them.
  - Each colour's card has a bar for its next flower. Its flower is faint until the first
    one has bloomed.
  - What grew since the last look is shown once. A tap skips it, and with "Remove
    animations" (Reduce Motion on iOS) the pond just shows the result.
  - A summary shows each colour's flowers in bloom and how far its next one is.
  - It grows from every day recorded so far, on any count, deleted counts included. Days
    without japa and resets take nothing away; undoing japa can.
  - "Edit total" on the summary changes the pond's total, for japa done before the app. No
    count changes, new japa is added on top, and "Use my recorded japa" takes it back.
  - Backup files carry the japa of deleted counts (`lotusCarried`) and the edit
    (`lotusAdded`), so the pond is the same after a restore. Both are in the new table
    `lotusEntity`. Versions 1 and 2 of the backup file can still be restored.
- **Sankalpa** (a new Home tile, new `:feature:sankalpa` module): a vow to do up to 10
  actions of your own every day, such as "Light the lamp", for as many days as you choose
  (1 to 365; 21, 40 and 108 are one tap away), with your intention. You tick the actions
  yourself each day; nothing is tied to your japa counts. Its card shows "Day 12 of 40",
  today's actions, and the days kept and missed; a completed one can be shared as text,
  without the actions and the intention.
  - A day is kept once every action is ticked. Yesterday can still be ticked or changed,
    for when you forgot; older days can't.
  - A missed day is marked and the vow goes on. When making a vow you can choose the
    traditional rule instead: a missed day starts it again from day 1.
  - Today is never missed until it is over. Days follow the phone's time zone.
  - A finished vow is saved with its result the next time the page opens, so a slip on the
    last day can be undone. You can end a vow early, and remove a past one, after confirming.
  - Sankalpas made in earlier builds, which followed japa of a count or group, become a
    single action such as "108 japa" and keep the days already kept.
  - Stored in `sankalpaEntity`, `sankalpaActionEntity` and `sankalpaTickEntity` (migrations
    `10.sqm`, `12.sqm` and `14.sqm`) and in backup files, since version 4.
    Older backups still restore, converted the same way; an older app refuses the new files.
- **Breathe** (a new Home tile, new `:feature:breath` module): a circle that grows
  and shrinks, with the phase and its seconds left. Rhythms: Even 4-4, Box 4-4-4-4
  and Om (in for 4, then A for 2, U for 4, M for 8 and a rest of 4). Sessions last 3, 5,
  10 or any number of minutes from 0.1 (6 seconds) to 60, and end with a whole breath.
  - Each side of the box can be 2 to 20 seconds instead of 4.
  - An Om is chanted as A, U and M, each twice as long as the one before and with its own
    name, countdown and pulse. The whole Om lasts 7, 14, 21, 28 or 35 seconds.
  - While chanting, a bar under the circle fills through A, U and M, and a faint ॐ is behind
    the letter. The circle and the countdown are dimmer during the rest.
  - The page remembers the rhythm, the seconds and the length you last chose. They are stored
    in `breathEntity` (migration `16.sqm`, schema version 17) and in backup files.
  - A short pulse marks each phase and a long one the end, if Haptics is on in
    Settings. The screen stays on while a session runs.
  - Leaving the app, or turning the phone, pauses the session. It resumes only when
    you say so.
  - With animations turned off on the phone, the circle stays still. Screen readers
    hear each phase. There is no Om audio.
- **Settings** (More → Settings): every app-wide setting on one page, with links to
  Reminders and Back up and restore. Changes are saved at once. The ⚙
  on the Japa page stays, and changes the same settings.
- **Count with eyes closed** (a button on every counter): a near-black
  full-screen mode. Tap anywhere to add one, swipe left to undo one, press and
  hold (or go back) to leave; a dim hint says so for a few seconds.
  - A new, stronger pulse at 27, 54 and 81 beads marks each quarter of a mala,
    besides the usual click per bead and long pulse at 108. It plays only in this
    mode and only when counting up.
  - The count's own sound and haptics, and the screen staying on, work as on the normal counter.
  - TalkBack and VoiceOver get the total and "Add one", "Undo one" and "Leave"
    as actions.
  - A locked count, or Big Minus without a goal, doesn't offer it. If the count
    is locked while it is open, the normal counter comes back.
- CI runs the instrumented end-to-end tests on an Android 17
  emulator on every pull request (the `e2e` job). They now also cover malas,
  count Insights and the Reminders page.
- CI builds the iOS app for the Simulator on every pull request (the `ios` job).
- **Reminders** (More → Reminders, none at first): up to 8 gentle notifications,
  each with its own time and days of the week.
  - A reminder can repeat every so many minutes or hours (10 minutes to 12 hours)
    until a time you choose, 9:00 PM at first. It keeps to those hours: they can't
    run past midnight, and one the phone held back until later is left out.
  - A reminder can be for a sankalpa. It then stops when the sankalpa ends and, on
    Android, is left out once that day's actions are all ticked.
  - iOS holds at most 64 notifications, so repeating ones there need the app to be
    opened now and then. The page says so.
  - Adding the first one asks for the notification permission; if that is refused, or removed later, the page says how
  to allow it. Unless you allow exact alarms, a reminder on Android can arrive a little
  late (at times by up to an hour); they are set again after a restart, an app update, or a clock or time
  zone change. New permissions: `POST_NOTIFICATIONS` and
  `RECEIVE_BOOT_COMPLETED`.
- Reminders are stored in their own table, `reminderEntity` (migrations `9.sqm` and
  `11.sqm`). They belong to the phone: backup files leave them out.
  A restore only unlinks a reminder from a sankalpa that isn't the same any more.
- Insights for each count, from its ⋮ menu or the 📊 button on its counter:
  total and what's left of the goal, today's japa, current and longest streak,
  best day, average on active days and a japa-per-day chart. A day counts when
  its net total is above 0, and the figures cover only the days recorded.
- Malas: the counter shows completed malas of 108 and the beads in the current
  one ("3 malas · 42 / 108"), with a stronger vibration when counting completes
  a mala. If the same tap reaches the goal or completes a group, only that
  vibration plays.
- **Keep screen on while counting** (Settings, on by default): the screen stays
  awake while a counter is open, unless the count is locked.
  Stored in a new `counterSettingsEntity` column (migration `8.sqm`, schema version 9) and in backup files. Backups made
  before it still restore, with the default.
- Back up and restore (More → Back up and restore): save all counts, groups,
  daily totals and settings to a JSON file you choose, and restore it later or
  on another phone. The file is checked completely first, you confirm before it
  replaces everything, and a bad, damaged or newer file changes nothing. No
  permission is needed. The file is not encrypted.
- Home page: the app now opens on a grid of tiles, one per section: Japa
  and More. Each tile is a `HomeTile` in
  `AppNavHost`, so a new section needs one tile and one route
  (`composeApp/.../home/HomeScreen.kt`).
- Testing: `deployments/emulator/smoke-test.ps1`, an emulator-only smoke test.
  It builds and installs the debug app on the `prana_pixel` emulator, walks
  the list, counter, menus, settings, More, group and Insights screens,
  checks the texts on each with `uiautomator dump`, and fails on any crash.
  It also adds a reminder, fires its alarm, opens its notification and removes it.
  It covers malas, count Insights, keeping the screen on,
  backup and restore through the system file picker, and a group reset
  unlocking a finished count.
  It covers the Settings page, Breathe, Sankalpa, Lotus and the reminders' choices too,
  and `-Part` runs only the parts you name.
  A reader that stays running on the emulator (`ScreenReader.java`) makes each
  look at the screen take about 0.1 seconds instead of 2.
- Testing: instrumented end-to-end tests in `androidApp/src/androidTest`
  (`AppEndToEndTest`), run with `:androidApp:connectedDebugAndroidTest` on the
  `prana_pixel` emulator. They cover the list, a new count, counter and global
  settings, the row and sort menus with delete and undo, More pages, and a
  group with Insights. The AndroidX Test Orchestrator with `clearPackageData`
  gives each test a clean install. New test-only dependencies:
  `androidx.test:runner`, `androidx.test:rules`, `androidx.test.ext:junit`,
  `androidx.test:orchestrator` and `androidx.compose.ui:ui-test-junit4`.

### Changed
- Docs: the Windows setup guide has a short section on starting the emulator, and the testing guide links to it. The
  release guides say when to build a draft release again, and name the rules of `stage`.
- Testing: the smoke test always closes the emulator and starts it again without its snapshot, in a window you can see,
  because one that has run for a while made steps fail.
- The VS Code test tasks (`.vscode/tasks.json`) run the tests of every module again.
- **Simpler docs:** the pages of `docs/` are merged into ten in `docs/guides/`, shorter than before, and `docs/README.md` says
  where to look. The first design plans are deleted; they stay in the git history.
- **Faster pull request checks:** the `verify` job is split into `static`, `tests` and `lint`, which run in parallel, and
  the modules with screenshots no longer run their tests twice. The rulesets on `main` and `stage` require the
  three instead of `verify`, and now the emulator tests (`e2e`) too.
- **New look:** the whole app has a cleaner look, the same on every phone. Pages are light grey with white cards, or black
  with dark grey cards at night, instead of sand and lilac. Buttons, links and progress are blue instead of orange, and
  what can't be taken back is red. Home, Japa, More and Settings have a large title, the other pages theirs in the
  middle. Settings are grouped in cards, with green switches and grey bars to choose from; ticks replace radio
  buttons and checkboxes, and dialogs have their buttons below a line. On the Japa list, + is at the top instead
  of floating at the bottom. The widget has the new background. The icons, the lotus pond and the dark pages for closed
  eyes stay as they were, and the font is still the phone's own.
- **Icons:** the buttons for back, reset, settings, menus, adding, removing and moving have drawn icons instead of
  characters such as "⚙", so they look the same on every phone and follow the light or dark theme. So do the − and +
  buttons of the silence form.
- **Colourful icons:** Home's tiles and shortcuts, the More and Settings pages, the widget and the buttons that open
  insights have drawn icons in colour instead of emoji, such as a pink lotus, a string of prayer beads and, for
  Silence, someone sitting still. They look the same on every phone. The Breathe page shows each rhythm's icon. The
  counter's large − and +, and the Japa list's sort and section arrows, are drawn too. Screen readers now say whether
  the list is in ascending or descending order, and whether a section is open.
- The insights of a count and of silence share one row for their numbers, and every page the same text for a number of days.
- **Edit shortcuts:** the choices are in groups that open and close with a tap and start closed, so the page is short.
  Each heading says how many of its shortcuts are chosen, such as "Japa · 2 chosen".
- **Backups hold more:** the last choices on the Breathe page, the last count, Home's shortcuts and
  the buttons of your widgets. A restore gives those to the widgets on your home screen, and what is left over to the
  next ones you add. Backup files are now version 9. Older backups still restore; an older app refuses the new files. Reminders are still not in them.
- Code only: the counter and the silence page have two ViewModels each, one of them for the count's groups and for the form
  after a sitting.
- Build: Detekt's check for magic numbers now covers the app's code. Before, it skipped `commonMain` and `androidMain`,
  where nearly all of it is. Layout and drawing code and tests stay out.
- Testing: the emulator smoke test covers silence (`-Part Silence`) and making a group from the counter, both also after the
  system closed the app.
- Testing: the emulator smoke test sets up its own data. Every part starts with an empty app, and the emulator's own data
  comes back at the end, also after a failed step or Ctrl+C.
- Build: the startup profile covers Home, on which the app opens, instead of only the counter. On the emulator the app starts
  no clearly faster for it.
- Testing: the emulator smoke test is split into files by what they do, with one file of steps for each part, in
  `deployments/emulator/smoke/`. It runs as before, with the same steps.
- Docs: the first design documents and the iOS plan are marked as history. The other pages were checked against the code and
  corrected, among them the decisions, the library versions, the pull request checks and the Mac setup, whose manual steps put
  the Android SDK in the wrong folder.
- Back up and restore is its own module, `:feature:backup`, instead of a part of `:feature:settings`. Nothing changes in the
  app or in backup files.
- Testing: the emulator smoke test checks that these come back after a restore, and finds Home on a day with japa. It has
  parts for Home's shortcuts and the widget (`-Part Shortcuts, Widget`), which also drag them into another order, and no longer depends on the shortcuts chosen on the emulator.
  It leaves the app before a reminder's alarm, because Prana shows none while it is open.
- **Reminders on time (Android):** once you allow "Alarms & reminders" in the phone's settings, reminders come at their
  exact time. The Reminders page has a button for it. Without it they can still be up to an hour late.
- **Lotus pond:** the pond and its summary name only the four colours, without the chakras and what they stand for. In
  the summary, what one flower is worth is now under the colour, and how far the next one is under its bar.
- **Lotus pond:** the words under the four cards open the summary, instead of a button at the top.
- **Lotus pond:** each colour now says how many japa its next flower still needs and what one flower is worth, instead of
  "Growing: 19 of 108 japa".
- **Lotus pond:** sunlight now moves over the stones on the bottom, a new picture without moss, and
  the water is turquoise. Touch
  the water and the ripples push the light along. With "Remove animations" (Reduce Motion on iOS) it stands still.
- **Lotus pond:** some of the water grass has a new picture and always stands upright.
- **Lotus pond:** on a phone on its side, a tablet or an open foldable, the numbers are now beside the pond instead of
  below it, where they left the pond only a strip.
- The app says that it is in English, Hindi and Telugu only. Before, the libraries' own translations made it look like 80 languages.
- **Screenshots:** those of the README and of the Google Play listing show the new look, and are now together in
  `docs/screenshots/`, in a folder for each feature. The phone ones have the size of a real phone (1080 × 2400), and the
  README also shows the widget at three sizes.
- Google Play: foldable screenshots are ready. The publishing guide says that Google may want an organization account
  for an app with breathing and meditation, asks for the trader status, and lists Google's next deadlines. It also gives
  the package name to enter when you create the app. The store name is now just Prana, in all three languages.
- Google Play: the store text also names malas, the screen staying on, and tablets and foldables, in all
  three languages.
- Google Play: the store text now covers Home's shortcuts, today's practice, the widget, box breath, backups and crash
  reports, and no longer says that data never leaves the phone, since you can share it or back it up.
- Google Play: the release notes are written for a first release on Google Play, and the Hindi and Telugu texts name
  everything the English one does. The store text says that the phone's own backup can include your data, and that undo is
  for a deleted or reset count.
- The Google Play screenshots have a clean status bar, as Google asks, and the store text has an alt text for
  each picture. The publishing guide no longer recommends a new signing key against its own advice.
- The privacy policy in the app also says that the moments of tapped thoughts are stored, like the one online.
- The privacy policy, in the app and online, says how long data is kept and how it is protected. Google Play asks for both.
- The **About** page and the Google Play text say that Prana is not a medical device, and to consult a healthcare
  professional for medical advice, as Google's health policy asks. The page scrolls when its text doesn't fit.
- Screen readers say what each switch in **Settings** is for, and a tap anywhere on its row turns it on or off.
- Android's own backup now has explicit rules for Android 12 and newer (`data_extraction_rules.xml`). What it
  backs up is the same as before: all of the app's data.
- Google Play: a feature graphic, phone screenshots and a 32-bit icon are ready in `docs/release/google-play/`.
  The guide uses the App Bundle that App Release builds, and its answer to the health apps form now names
  meditation and relaxation.
- On Android, **Check for updates** and **Share Prana** open Google Play instead of GitHub. The
  iPhone app still opens GitHub.
- **Prana now needs Android 12 or newer** (minSdk 31, was 24). It doesn't run
  properly on Android 7, where `kotlinx-datetime` misses the `java.time` it needs.
  Android 8 to 11 are dropped by choice; phones on them get no more updates.
- **The app now targets Android 17** (targetSdk 37, was 35; compileSdk 37.2).
  Google Play requires at least 36 for new apps and updates since 2026-08-31.
  No app code needed changing. The `prana_pixel` emulator, the setup scripts
  and CI's `e2e` job now use Android 17 (API 37.2) too, with 6 GB of emulator
  storage, because the default 800 MB is too small to install the app.
- README brought up to date: Home page in the features, iPhone
  install, macOS setup, the App Release / Code Release workflows and
  the emulator smoke test.
- README screenshots replaced with current ones taken on the `prana_pixel`
  emulator (Home, Japa list, counter in dark theme, eyes closed, Sankalpa,
  Lotus pond and Breathe),
  kept in `docs/screenshots/` and left out of GitHub Pages. The old pictures
  showed the counter's first design.
- The debug app (`com.shivavashi.prana.dev`) is now named **prana-debug** on
  the launcher, so it can't be mistaken for the release app, **Prana**
  (`androidApp/src/debug/res/values/strings.xml`).
- The Japa list is no longer the first screen. It has a back arrow to Home,
  and a tapped group link now opens the Japa list to import it.
- Coverage: Compose resource code generated under `com.shivavashi.prana.*`
  (modules that set `packageOfResClass`) is now excluded like the default
  `pranaapp.*` package already was.
- Testing: the emulator smoke test and `AppEndToEndTest` start from Home.
  `androidApp` unit tests now use Robolectric, with Android resources included.
- All user-facing text in the counter feature (screens, dialogs, menus,
  snackbars, accessibility labels, share and feedback text, the privacy policy)
  now comes from Compose Multiplatform resources
  (`feature/counter/src/commonMain/composeResources/values/strings.xml`)
  instead of literals in Kotlin, so the app can be translated. The English
  text is unchanged. Day counts in group lines and Insights now use plural
  rules ("1 day" / "3 days").
- Build: feature modules (`prana.kmp.feature`) enable Android resources so
  Compose resources are packaged.
- Release: **Code Release** is now started from Actions (Run workflow), like
  App Release: it validates the version, runs the quality gate, creates a
  `code-v<version>` tag (allowed alongside an app release's `v<version>`;
  stable code releases may carry a suffix such as `1.0.1-a`) and publishes a release titled `v<version> (source)`: a source-code-only GitHub Release (no APK or App
  Bundle, never marked latest) with notes from `CHANGELOG.md` and optional
  GitHub-generated notes. Pushing a tag no longer starts a release.
- Release workflows renamed to match what they do: **Create Release**
  (`create-release.yml`) is now **App Release** (`app-release.yml`), and
  **Release** (`release.yml`) is now **Code Release** (`code-release.yml`).
- CI: Workflow Lint (`actionlint.yml`), Dependency Review
  (`dependency-review.yml`) and Pull Request Body (`pr-body.yml`) now call the
  shared workflows in `shiva-vashi/shared-workflows` at `@v1`. Dependency
  Review adds the required check `review / Dependency Review` on PRs to
  `main`; `verify` stays required. The PR, App Release, Code Release and
  Record screenshots workflows stay in this repository, because the shared
  build, test, audit and release workflows are for Python projects. The PR
  template gains a `## Checks` section that Pull Request Body fills in.
- CI: App Release and Code Release now only read the Gradle cache
  (`cache-read-only: true`), so a release run can't write cache entries that
  later `main` runs restore (CodeQL cache-poisoning alert).
- `main` now requires the `verify` and `review / Dependency Review` checks and no approval, since
  there is one maintainer. Vulnerabilities can be reported privately on GitHub.
- Code only: the app's settings have a repository of their own, `SettingsRepository`, instead of being part of
  `CountsRepository`. Saved settings and backup files stay as they are.
- Code only: pages share one error message effect, number field, section title and hint text from `:core:designsystem`,
  instead of each having a copy.
- Code only: the tap feedback of the whole app and going back a page moved from `:feature:counter` to
  `:core:designsystem`.

### Removed
- **The APK on GitHub:** App Release no longer builds or publishes `Prana.apk`, and the README and the page of shared group
  links no longer offer it. The Android app will come from Google Play; App Release still makes the `.aab` for it.
  The 1.0.0 releases and their tags are deleted from GitHub.
- Code only: `groupMemberEntity.baseline` (always 0) and `japaGroupEntity.collapsed` (never set), from an earlier design of
  groups (migration `21.sqm`, schema version 22). Groups and their totals stay the same, and a new group still never gets
  the id of a deleted one. New backup files leave both out, and older ones still restore.
- Code only: the `:core:analytics` module, whose crash reporter did nothing. Crash reports, sent only by you, stay as
  they are.
- Code only: the analytics tracker and its events, which nothing used. Prana still has no analytics.
- `feature/counter/screenshots/counter_light.png`, `counter_dark.png` and
  `counter_settings_dialog.png`: no test records them anymore and nothing
  links to them.
- `CODE_OF_CONDUCT.md` and `SECURITY.md`: GitHub now shows the organization's
  copies from `shiva-vashi/.github`. `CONTRIBUTING.md` links to those.
- The GitHub release, deployment and branch protection guides (`docs/release/release-on-github.md`,
  `docs/operations/deployment.md` and `docs/ci/branch-protection.md`). The release workflows are unchanged, and
  the Code Release steps are now in `docs/release/code-release.md`.

### Fixed
- **Typing on a page:** the field you tap stays above the keyboard. Before, on Android, the note of a silence with thoughts
  could be hidden while you typed it, with an empty gap above the keyboard.
- A tap that completes a mala always vibrates for it, also when you correct or reset the count right after it. Before, the
  vibration could be lost.
- Changes are saved in the order you made them, and go on being saved when you leave the page. Before, two quick
  corrections of a count could end with the older one.
- A backup finishes saving when you leave the page meanwhile. Before, half a file could be left.
- The screen stays on when a page that keeps it on follows another one. Before, the page that closed let it turn off.
- **Silence:** tapping a thought no longer sets the bell's alarm again. On iPhone, music that the bell interrupted can go on
  after it.
- The widget keeps following Home's shortcuts after an error. Before, it stood still until the app was started again.
- **Android:** a stuck database call no longer holds up a reminder's or a silence's broadcast for more than 8 seconds.
  Before, Android could report the app as not responding.
- **Crash report:** its shortcut also works from the widget right after the app starts, and a full phone no longer closes the
  app when you answer the question.
- A quick double tap no longer opens a page twice.
- The insights, the sankalpas and the reminders move on to the new day at midnight while they are open. Before, they
  waited until you came back or changed something.
- A completed count is active again when its goal is raised or removed. Before, it stayed locked below its new goal.
- Restoring an older backup keeps this phone's shortcuts on Home, apart from those to a count, group or sankalpa. Before, it
  brought the first ones back.
- Correcting **Japa done** to 0 now takes the japa out of today's total, the insights and the lotus pond, as any other
  correction does. Before, a number typed by mistake stayed there.
- The privacy policy's website no longer shows the internal guides, architecture and reference pages.
- The setup scripts install only on the `prana_pixel` emulator, never on a phone that is connected, and install the
  current app instead of an old file. They also repair an emulator recorded as `android-0`, whose graphics crash.
- `phone.ps1 install` and the phone guide put the release build on a phone, not the debug build. Its counts are separate:
  to bring them over from the debug app, make a backup there and restore it in Prana, which
  replaces what Prana already holds.
- `setup.ps1` asks for PowerShell 7 instead of failing in Windows PowerShell 5.1, and stops when the app can't be
  installed or launched.
- Android no longer shows a reminder's notification while Prana is on screen. The next one comes as usual.
- A reminder that Android holds back is no longer skipped when the app updates or the clock changes meanwhile.
- "Choose a time after…" on a repeating reminder goes away when you change its first time.
- `bundleRelease` stops with an explanation when `keystore.properties` is missing. Before, it signed the bundle with
  the debug key, which Google Play refuses. `assembleRelease` still falls back to that key for local testing.
- The privacy policy online says, like the one in the app, that reminders never name your sankalpas either.
- What you typed in a form is still there when Android closes the app in the background and you come back: a new
  sankalpa, the form after a silence and its minutes, and **New group** and **Edit group**. An open dialog on a
  count's page opens again too.
- Pages you can't see no longer read the database in the background: the Japa list, a count, a group, Reminders, Breathe
  and Settings stop 5 seconds after you leave them. A count that changed meanwhile doesn't vibrate when you return.
- A count deleted from a group's page can be brought back with **Undo**, as on the Japa page. Before, the page
  didn't offer it.
- "Days left", the pace per day and "Ended" of a group move on at midnight and when you return to the app. Before,
  a page left open kept showing the day before until something was counted or changed.
- **New group** opened from a count's page refuses the name of a group you already have, as on the Japa page.
- Reminders keep following your changes after an error. Before, one alarm that couldn't be set stopped it until the app
  was started again, and on iOS an error could close the app. An error is now logged, holds up no other reminder and is
  tried again with the next change.
- Only one part of the app sets reminders now: it follows what is saved. Before, the Reminders page set them too, even
  for a sankalpa that is over.
- A database error no longer closes the app. A failed read is tried again until it works, a failed read of
  the last Breathe choices falls back to the usual ones, and an alarm of a reminder or silence that fails is
  dropped. Every one of them, and every failed save, is now logged, without any titles or notes.
- Settings changed quickly one after another are all saved. Before, one could be lost, or a switch could jump
  back for a moment. This covers the Settings page and the Japa page's ⚙ and sort order.
- Android reminders no longer go quiet when a sankalpa comes back, for example after a backup is restored or an
  action is unticked: the alarm is set again at once. A reminder that can't be read when it is due is tried
  again 15 minutes later. One that Android holds back a little still comes if the app is opened in the meantime.
- A change on the Reminders page that can't be made because the saved reminders can't be read says so after 5
  seconds. Before, it waited without a word and held up every later change.
- A group link with a year above 9999 no longer makes every later backup impossible to restore, and
  backups already made that way now restore, without that date. A link's target can be 99,999,999 at
  most, as in the app; a larger one gave a negative daily pace.
- The bell of a silence:
  - Swiping it away closes it for good. Before, opening the app within a minute rang it again.
  - Without the notification permission it stops after a minute, even if the app was closed.
  - It still rings after the phone restarts or the app is updated during the silence.
- A new count made inside a group is saved together with its place in the group. Before, a storage failure between the
  two could leave the count outside the group.
- Every number field takes digits from Hindi and other keyboards and shows them as 0 to 9. Before, Silence and
  the pond's "Edit total" dropped them, and in Breathe they showed but Start stayed off.
- Pages stop updating while the app is in the background, to save battery. The silence page no longer ticks four times
  a second then; its bell still rings.
- A group link's description is cut at 120 characters, as in the group dialog. Before, a link could bring 200, and
  editing the group then cut it. Groups already saved keep their whole description.
- Release builds number themselves above v1.0.0, so Android accepts them as updates.
- The counter's title no longer gets cut short ("Om Namah Shiva…") by the
  Insights button: it is slightly smaller, can use two lines, and the bar grows
  with a large phone font.
- After the phone's time zone changes, japa is recorded on the new local day
  right away. Before, the daily history kept using the old time zone until the
  app restarted.
- "Reset all to 0" on a group now unlocks finished counts, so they can be counted
  again. Before, they showed 0 but stayed locked.
- Emulator smoke test: typing into a dialog field no longer closes the dialog.
  The script used to press Back to hide the keyboard, and a Back that arrived
  while the keyboard was still opening closed the Rename dialog too, so the
  title was never saved and every later step was skipped. It now waits until
  the keyboard is fully open, presses Back only when the keyboard covers part
  of the dialog (the New group dialog), and fails clearly if the dialog closed.
  It also waits for the keyboard before clearing the field, and retries the
  clear-and-type if the field doesn't hold exactly the typed text: a lost first
  key used to leave part of the old title behind ("Smoke Count26-12-15T04:54").

### Security
- App Release and Code Release now release the branch you choose under GitHub's **Use workflow
  from**, instead of a separate branch field. A run on `stage` can no longer write to the build
  cache that `main` uses (CodeQL `actions/cache-poisoning/poisonable-step`). Other branches are
  refused, and stable releases still come only from `main`.
- Tapping a group link asks before it adds the group. Before, any web page could add groups.
- CI: the third-party actions are pinned to exact commits, because the release job holds the signing key.

## [1.0.0] - 2026-12-11

First public release.

### Added
- Release: a **Create Release** workflow (Actions → Run workflow) that
  validates a version, runs the quality gate, builds the signed APK and App
  Bundle, tags the commit and publishes the GitHub Release (stable or
  pre-release, optional draft).

### Fixed
- Counter taps no longer click twice: Compose 1.13 plays the system touch sound
  on every click, on top of the counter's own click.
- Going back from a page no longer leaves a blank white screen: back never
  pops the Japa list (the start page) off the navigation stack.

### Changed
- Build: Kotlin no longer warns that the iOS Simulator test task is disabled on
  Windows and Linux. The remaining Gradle deprecations come from Kover and
  SQLDelight; the setup guide lists each one and its upstream fix.
- Build: Detekt 1.23.8 → 2.0.0-alpha.8 (plugin id `dev.detekt`), which clears its
  Gradle deprecations. The rule limits are unchanged, and `detekt` now also runs
  the type-aware tasks that many of its rules need.
- Build: Gradle deprecations no longer print a full stack trace each in CI logs.
- Build: Gradle wrapper 9.9.3 → 9.9.4 (every other dependency was already on
  its latest stable release). Kotlin compiler warnings now fail the build;
  Gradle deprecations are listed as warnings.
- Build: replaced the deprecated `compose.*` dependency shortcuts with version
  catalog entries, and migrated deprecated code (kotlinx-datetime `dayOfMonth`
  → `day`, swipe-to-delete without `confirmValueChange`).
- The global Click sound and Haptics settings now apply to every button in the
  app, not just the counter. The counting buttons still follow each count's own
  setting (or the global default).
- Build upgraded to Gradle 9.9.3, AGP 9.5.3, Kotlin 2.5.0 and Compose
  Multiplatform 1.13.0, with the library updates from Dependabot (Koin 4.2,
  SQLDelight 2.4, kotlinx-datetime 0.8, coroutines 1.11, navigation 2.10,
  Robolectric 4.18, Roborazzi 1.81, Kover 0.9), activity-compose 1.13, the
  ktlint Gradle plugin 15 (code reformatted to its rules) and newer GitHub Actions.
- New `:androidApp` module: the Android app shell (`MainActivity`,
  `PranaApplication`, manifest, icons, signing, build types, R8 rules, baseline
  profile). AGP 9 no longer lets an Android app share a module with Kotlin
  Multiplatform, so `:composeApp` is now a shared KMP library (`prana.kmp.app`)
  that also builds the iOS framework. APKs and bundles are now under
  `androidApp/build/outputs/`; use `:androidApp:installDebug`, `:androidApp:lintDebug`
  and `:androidApp:bundleRelease`.
- KMP library modules use AGP 9's `com.android.kotlin.multiplatform.library`.
  Android tests moved from `src/androidUnitTest` to `src/androidHostTest`, and
  the screenshot tasks are now `verifyRoborazziAndroidHostTest` and
  `recordRoborazziAndroidHostTest`.
- compileSdk is now 37.1 (required by Compose 1.13); targetSdk stays 35.
- `kotlin.time.Clock` and `Instant` replace the ones removed from kotlinx-datetime.
- Outlined buttons keep the app's orange text and outline border (Material 3 in
  Compose 1.13 switched the default to grey). Screenshot baselines re-recorded
  for Roborazzi's taller Pixel 5 frame.
- Screenshot verification allows up to 0.1% of pixels to differ, so baselines
  recorded on Windows or macOS no longer fail on Linux CI (OS anti-aliasing
  differs by about 0.01%). The Record screenshots workflow now re-runs the PR
  workflow after committing new baselines, so the required `verify` check updates.
- Compose UI tests use the v2 `runComposeUiTest` (the v1 API is deprecated).

### Added
- README: app icon, badges, screenshots, feature list, download section and
  license section; MIT license.
- GitHub issue templates: bug report and feature request forms; blank issues
  point to the contributing guide.
- Pull request template, `SECURITY.md`, `CODE_OF_CONDUCT.md` (Contributor
  Covenant 2.1), and Dependabot (Gradle and GitHub Actions, one grouped PR
  every two months).

### Changed
- The PR workflow also runs on pushes to `main`, so `main` shows a build and
  test status and the README CI badge tracks `main`.
- Coverage gate: merged Kover report across all modules; `:koverVerify` fails the
  PR and Release workflows below 90% line coverage. Generated code, test fakes
  and OS entry points are excluded.
- Tests for every list and counter dialog, list and group menus, sorting, the
  Completed section, snackbars, group insights, the More/Privacy/Licences pages,
  group use cases, `Outcome`, the loggers and analytics.
- `Record screenshots` workflow: re-records Roborazzi baselines on Linux and
  commits them, so they match the OS that verifies them in CI.

### Changed
- CI runs the gitleaks CLI directly (no licence needed for organization repos)
  and installs only `platform-tools` in `setup-android`.
- `:composeApp` unit tests run on the debug variant only.

### Added
- Documentation set: arc42 architecture pages (`docs/architecture/`), guides,
  reference and operations pages, and `CONTRIBUTING.md`.

### Changed
- README project layout now describes the real modules; docs index links the new pages.
- Existing setup, release, CI and plan docs are linked from the new pages in place.
  The iOS known gaps and the unbuilt master-page design are listed under risks.
- `docs/setup/setup.md` no longer describes the Phase 0 scaffold.
- Code reorganized with no change in behavior: the `JapaCount`/`JapaGroup` models are now
  `Count`/`CountGroup` (database tables unchanged, so saved data is kept). `:feature:counter`
  is split into `list`, `detail`, `groups`, `insights`, `more`, `common` and `navigation`
  packages, and the More / About / Privacy / Licences screens moved there from `:composeApp`.
  Large screen files are split into smaller ones. Sharing now uses one platform implementation
  (`PlatformActions`). Removed the empty `core/network`, `core/datastore` and `core/ui` folders.

### Added
- Named japa counts with optional goals; Big Plus, Big Minus (counts down
  from the goal, past zero) and Classic views; type a count directly.
- Sort by count, start date or title; rename, reset and delete with undo.
- Groups: shared targets across counts with optional target date, days left
  and daily pace; counts can be in several groups; Completed section.
- Click sound and haptics, per count or as defaults; night mode.
- More page: send feedback, rate, share, privacy policy, about, licences.
- App icon.

### Privacy
- Fully offline: no internet permission, no analytics, no accounts.


### Added
- KMP + Compose Multiplatform enterprise foundation (Phases 0–7):
  modularized architecture with a compiler-enforced dependency rule,
  `build-logic` convention plugins, Detekt/ktlint/Kover quality gates, GitHub
  Actions CI, Koin DI, SQLDelight local-first persistence, Material 3 theming,
  and a full test pyramid (unit, ViewModel, repository, UI, screenshot).
- **Japa Counter** vertical slice: increment, persist across restart,
  reset-with-confirm, and per-day history.
- Release hardening: R8/ProGuard, signed App Bundle, vendor-neutral
  crash/analytics interfaces, baseline profile, and secret scanning.

[Unreleased]: https://github.com/shiva-vashi/Prana-App/compare/v1.1.0...main
[1.1.0]: https://github.com/shiva-vashi/Prana-App/compare/fb2c3c236ffbdfb5d8e6262e3bb66f25881895df...v1.1.0
[1.0.0]: https://github.com/shiva-vashi/Prana-App/tree/fb2c3c236ffbdfb5d8e6262e3bb66f25881895df
