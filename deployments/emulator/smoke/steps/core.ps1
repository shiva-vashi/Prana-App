# Part Core: the Japa list, the counter, its settings, reminders, More, backups and groups.

$eyes = 'Counting with eyes closed.'
$core = @(
    # The runner has just started the empty app.
    @{ Name = 'Home screen'; Do = 'none'; Expect = '=Prana', '=Japa', '=Sankalpa', '=Breathe', '=Lotus', '=More' }
    @{ Name = 'Open Japa'; Do = 'tap'; Arg = 'Japa'; Expect = '=Add', '=Settings' }
    @{ Name = 'List screen'; Do = 'none'; Expect = '=Japa', '=Add', '=Settings', '=More' }
    @{ Name = 'Add menu'; Do = 'tap'; Arg = 'Add'; Expect = '=New count', '=New group' }
    @{ Name = 'New count opens counter'; Do = 'tap'; Arg = 'New count'; Expect = '=0', 'japa done', '=Undo one', '=Add one' }
    @{ Name = 'Add one counts 1'; Do = 'tap'; Arg = 'Add one'; Expect = '=1', 'japa done', '=Back', '=Insights', '=Reset to 0', '=Settings'; Absent = $signs }
    @{ Name = 'Counter settings dialog'; Do = 'tap'; Arg = 'Settings'; Expect = 'Goal (empty = none)', '=View', 'Default (Big Plus)', '=Click sound', '=Haptics', '=Cancel' }
    @{ Name = 'Counter settings cancel'; Do = 'tap'; Arg = 'Cancel'; Expect = '=Add one'; Absent = 'Goal (empty = none)' }
    @{ Name = 'Back to list'; Do = 'back'; Expect = '=Japa', '=Add', '=Settings', '=More', '=More options'; Absent = $signs + '=+' }
    @{ Name = 'Row menu'; Do = 'menuFor'; Arg = '^1 · Started', 'More options'; Expect = '=Rename', 'Groups…', '=Settings', '=Reset to 0', '=Delete' }
    @{ Name = 'Rename dialog'; Do = 'tap'; Arg = 'Rename'; Expect = '=Title', '=Save', '=Cancel' }
    @{ Name = 'Type new title'; Do = 'type'; Arg = 'Title', $count; Expect = "=$count" }
    @{ Name = 'Save title'; Do = 'tap'; Arg = 'Save'; Expect = "=$count", '=Japa' }
    @{ Name = 'Open the count'; Do = 'tap'; Arg = $count; Expect = '=Add one', '=0 malas · 1 / 108' }
    @{ Name = 'Tap the number to set it'; Do = 'tap'; Arg = '^1 done'; Expect = '=Set count', '=Japa done' }
    @{ Name = 'Type eight digits'; Do = 'type'; Arg = 'Japa done', '12345678'; Expect = '=12345678' }
    @{ Name = 'Type one short of a mala'; Do = 'type'; Arg = 'Japa done', '107'; Expect = '=107' }
    @{ Name = 'Save the number'; Do = 'tap'; Arg = 'Save'; Expect = '=107', '=0 malas · 107 / 108' }
    @{ Name = 'One more completes a mala'; Do = 'tap'; Arg = 'Add one'; Expect = '=108', '=1 mala · 0 / 108' }
    @{ Name = 'Count insights'; Do = 'tap'; Arg = 'Insights'; Expect = '=Total', '=Current streak', '=Longest streak', '=1 day', '108 on ', ': 108' }
    @{ Name = 'Back to the counter'; Do = 'back'; Expect = '=Add one', '=1 mala · 0 / 108' }
    @{ Name = 'Back to list'; Do = 'back'; Expect = "=$count", '=Japa' }
    @{ Name = 'Row menu again'; Do = 'menuFor'; Arg = $count, 'More options'; Expect = '=Delete' }
    @{ Name = 'Delete dialog'; Do = 'tap'; Arg = 'Delete'; Expect = $count, '=Cancel' }
    @{ Name = 'Confirm delete'; Do = 'tap'; Arg = 'Delete'; Expect = "Deleted $lq$count$rq", '=Undo' }
    @{ Name = 'Snackbar Undo restores'; Do = 'tap'; Arg = 'Undo'; Expect = "=$count" }
    @{ Name = 'Row menu for reset'; Do = 'menuFor'; Arg = $count, 'More options'; Expect = '=Reset to 0' }
    @{ Name = 'Reset dialog'; Do = 'tap'; Arg = 'Reset to 0'; Expect = "Reset $lq$count$rq to 0?", '=Cancel' }
    @{ Name = 'Confirm reset'; Do = 'tap'; Arg = 'Reset'; Expect = "=Reset $lq$count$rq to 0", '=Undo' }
    @{ Name = 'Undo brings the number back'; Do = 'tap'; Arg = 'Undo'; Expect = '108 · Started'; Absent = '=Undo' }
    @{ Name = 'Sort menu'; Do = 'tap'; Arg = 'Sort'; Expect = '=Japa count', 'Started date', '=Descending', '=Title'; Absent = $signs }
    @{ Name = 'Close sort menu'; Do = 'back'; Expect = '=Japa'; Absent = '=Japa count' }
    @{ Name = 'Global settings'; Do = 'tap'; Arg = 'Settings'; Expect = "=Defaults for every count that doesn't set its own.", '=Theme', '=Phone setting', '=Light', '=Night'; Absent = "doesn\'t" }
    @{ Name = 'Back from settings'; Do = 'back'; Expect = '=Japa', '=Add' }
    @{ Name = 'Settings for counting'; Do = 'tap'; Arg = 'Settings'; Expect = '=Keep screen on while counting'; Absent = '=Count with volume keys' }
    @{ Name = 'Keep screen on'; Do = 'switch'; Arg = 'Keep screen on while counting', $true }
    @{ Name = 'Save settings'; Do = 'tap'; Arg = 'Save'; Expect = "=$count"; Absent = '=Keep screen on while counting' }
    @{ Name = 'Open the count'; Do = 'tap'; Arg = $count; Expect = '=Add one', '=108' }
    @{ Name = 'Screen is kept on'; Do = 'run'; Arg = { $null = Wait-For 'the app to keep the screen on' { Test-ScreenKeptOn } } }
    @{ Name = 'Count with eyes closed'; Do = 'tap'; Arg = 'Count with eyes closed'; Expect = "$eyes 108 done."; Absent = '=Add one' }
    @{ Name = 'Tap near a corner adds one'; Do = 'run'; Arg = { Adb shell input tap 200 500 }; Expect = "$eyes 109 done." }
    @{ Name = 'Screen is still kept on'; Do = 'run'; Arg = { $null = Wait-For 'the app to keep the screen on' { Test-ScreenKeptOn } } }
    @{ Name = 'Swipe left undoes one'; Do = 'run'; Arg = { Adb shell input swipe 800 1200 300 1200 200 }; Expect = "$eyes 108 done." }
    @{ Name = 'Press and hold leaves'; Do = 'run'; Arg = { Adb shell input swipe 500 1200 500 1200 1500 }; Expect = '=108', '=Add one'; Absent = $eyes }
    @{ Name = 'Eyes closed again'; Do = 'tap'; Arg = 'Count with eyes closed'; Expect = "$eyes 108 done." }
    @{ Name = 'Back leaves only that mode'; Do = 'back'; Expect = '=108', '=Add one'; Absent = $eyes }
    @{ Name = 'Eyes closed before locking'; Do = 'tap'; Arg = 'Count with eyes closed'; Expect = "$eyes 108 done." }
    @{ Name = 'Locking the phone leaves that mode'; Do = 'run'; Arg = { Invoke-LockAndUnlock }; Expect = '=108', '=Add one'; Absent = $eyes }
    @{ Name = 'Back to list'; Do = 'back'; Expect = "=$count", '=Japa' }
    @{ Name = 'Screen may turn off again'; Do = 'run'; Arg = { $null = Wait-For 'the app to let the screen turn off' { -not (Test-ScreenKeptOn) } } }
    @{ Name = 'Settings for the eyes-closed button'; Do = 'tap'; Arg = 'Settings'; Checked = 'Show eyes-closed button' }
    @{ Name = 'Hide the button'; Do = 'switch'; Arg = 'Show eyes-closed button', $false; Unchecked = 'Show eyes-closed button' }
    @{ Name = 'Save settings'; Do = 'tap'; Arg = 'Save'; Expect = "=$count"; Absent = '=Show eyes-closed button' }
    @{ Name = 'The counter has no such button'; Do = 'tap'; Arg = $count; Expect = '=Add one', '=Undo one'; Absent = '=Count with eyes closed' }
    @{ Name = 'Back to list'; Do = 'back'; Expect = "=$count", '=Japa' }
    @{ Name = 'Settings again'; Do = 'tap'; Arg = 'Settings'; Unchecked = 'Show eyes-closed button' }
    @{ Name = 'Show the button'; Do = 'switch'; Arg = 'Show eyes-closed button', $true; Checked = 'Show eyes-closed button' }
    @{ Name = 'Save settings'; Do = 'tap'; Arg = 'Save'; Expect = "=$count"; Absent = '=Show eyes-closed button' }
    @{ Name = 'The counter has it again'; Do = 'tap'; Arg = $count; Expect = '=Add one', '=Count with eyes closed' }
    @{ Name = 'Back to list'; Do = 'back'; Expect = "=$count", '=Japa' }
    @{ Name = 'More screen'; Do = 'tap'; Arg = 'More'; Expect = '=Send feedback', '=Check for updates', '=Share Prana', '=Edit shortcuts', '=Reminders', '=Privacy policy', '=About', '=Open-source licences' }
    @{ Name = 'Reminders, none yet'; Do = 'tap'; Arg = 'Reminders'; Expect = '=Add a reminder', 'Get a gentle reminder'; Absent = '=Remove' }
    @{ Name = 'Add a reminder'; Do = 'tap'; Arg = 'Add a reminder'; Expect = '=Reminder time', '=OK' }
    @{ Name = 'The first one asks permission'; Do = 'tap'; Arg = 'OK'; Expect = '=Allow' }
    @{ Name = 'Allow notifications'; Do = 'run'; Arg = { Invoke-SystemTap 'Allow' }; Expect = '=Repeat during the day', '=Remove'; Absent = 'allowed to show notifications' }
    @{ Name = 'Repeat it'; Do = 'switch'; Arg = 'Repeat during the day', $true; Expect = '=Every', '=Until', '=16 times a day, from 6:00 AM to 9:00 PM' }
    @{ Name = 'Repeat it no more'; Do = 'switch'; Arg = 'Repeat during the day', $false; Absent = '=Until' }
    @{ Name = 'Save it'; Do = 'tap'; Arg = 'Save'; Expect = '=6:00 AM', '=Every day'; Absent = '=Save', '=Remove' }
    @{ Name = 'Reminder alarm is set'; Do = 'run'; Arg = { $null = Wait-For 'the reminder alarm' { Test-ReminderAlarm } } }
    @{ Name = 'No notification while the app is open'; Do = 'run'; Arg = { Invoke-ReminderAlarm -LeftOut -InUse } }
    @{ Name = 'Alarm shows the notification'; Do = 'run'; Arg = { Invoke-ReminderAlarm } }
    @{ Name = 'Notification text'; Do = 'run'; Arg = { Adb shell cmd statusbar expand-notifications }; Expect = '=Time for japa', '=A quiet moment for your practice today.' }
    @{ Name = 'Tap it opens the app'; Do = 'tap'; Arg = 'Time for japa'; Expect = '=Add a reminder' }
    @{ Name = 'Notification is gone'; Do = 'run'; Arg = { $null = Wait-For 'the notification to go' { -not (Test-ReminderShown) } } }
    @{ Name = 'Remove the reminder'; Do = 'run'; Arg = { Invoke-Taps '6:00 AM', 'Remove' }; Expect = '=Add a reminder'; Absent = '=Remove' }
    @{ Name = 'Reminder alarm is gone'; Do = 'run'; Arg = { $null = Wait-For 'the alarm to go' { -not (Test-ReminderAlarm) } } }
    @{ Name = 'Back from reminders'; Do = 'back'; Expect = '=Privacy policy' }
    @{ Name = 'Privacy policy'; Do = 'tap'; Arg = 'Privacy policy'; Expect = 'Last updated', 'In short' }
    @{ Name = 'Back from privacy'; Do = 'back'; Expect = '=About' }
    @{ Name = 'About'; Do = 'tap'; Arg = 'About'; Expect = 'A simple, private japa counter.', 'Made by Shiva Vashi' }
    @{ Name = 'Back from about'; Do = 'back'; Expect = '=Open-source licences' }
    @{ Name = 'Licences'; Do = 'tap'; Arg = 'Open-source licences'; Expect = 'icence' }
    @{ Name = 'Back from licences'; Do = 'back'; Expect = '=Privacy policy' }
    @{ Name = 'Backup page'; Do = 'tap'; Arg = 'Back up and restore'; Expect = '=Back up to a file', '=Restore from a file' }
    @{ Name = 'Back up to a file'; Do = 'run'; Arg = { Save-BackupFile }; Expect = '=Backup saved.' }
    @{ Name = 'Back from backup'; Do = 'back'; Expect = '=Privacy policy' }
    @{ Name = 'Back to list'; Do = 'back'; Expect = "=$count", '=Japa' }
    @{ Name = 'Open the count'; Do = 'tap'; Arg = $count; Expect = '=Add one', '=108' }
    @{ Name = 'Count after the backup'; Do = 'tap'; Arg = 'Add one'; Expect = '=109' }
    @{ Name = 'Back to list'; Do = 'back'; Expect = "=$count", '109 · Started' }
    @{ Name = 'More screen'; Do = 'tap'; Arg = 'More'; Expect = '=Back up and restore' }
    @{ Name = 'Backup page'; Do = 'tap'; Arg = 'Back up and restore'; Expect = '=Restore from a file' }
    @{ Name = 'Pick the backup'; Do = 'run'; Arg = { Open-BackupFile }; Expect = '=Replace everything?', '=Replace', '=Cancel' }
    @{ Name = 'Restore it'; Do = 'tap'; Arg = 'Replace'; Expect = '=Backup restored.' }
    @{ Name = 'Damaged file is refused'; Do = 'run'; Arg = { Open-DamagedBackupFile }; Expect = 'or it is damaged. Nothing was changed.'; Absent = '=Replace everything?' }
    @{ Name = 'Back from backup'; Do = 'back'; Expect = '=Privacy policy' }
    @{ Name = 'The backed up count is back'; Do = 'back'; Expect = "=$count", '108 · Started'; Absent = '109 · Started' }
    @{ Name = 'Add menu'; Do = 'tap'; Arg = 'Add'; Expect = '=New group' }
    @{ Name = 'New group dialog'; Do = 'tap'; Arg = 'New group'; Expect = '=Name', 'Target count', '=Save', '=Cancel' }
    @{ Name = 'Type group name'; Do = 'type'; Arg = 'Name', $group; Expect = "=$group" }
    @{ Name = 'Type group target'; Do = 'type'; Arg = 'Target count', '1000'; Expect = '=1000' }
    @{ Name = 'Save group'; Do = 'tap'; Arg = 'Save'; Expect = "=$group", '0 / 1,000 japa' }
    @{ Name = 'Group options menu'; Do = 'menuFor'; Arg = $group, 'Group options'; Expect = '=New count', '=Insights', '=Export', '=Edit', '=Reset all to 0', '=Delete' }
    @{ Name = 'Insights'; Do = 'tap'; Arg = 'Insights'; Expect = '0% done · 1,000 to go', 'Daily progress', 'Share by count' }
    @{ Name = 'Back from insights'; Do = 'back'; Expect = "=$group", '=Japa' }
    @{ Name = 'Count settings from the row'; Do = 'menuFor'; Arg = $count, 'More options'; Expect = '=Settings' }
    @{ Name = 'Count settings dialog'; Do = 'tap'; Arg = 'Settings'; Expect = '=Goal (empty = none)' }
    @{ Name = 'Type a goal one away'; Do = 'type'; Arg = 'Goal (empty = none)', '109'; Expect = '=109' }
    @{ Name = 'Save the goal'; Do = 'tap'; Arg = 'Save'; Expect = '108 / 109 · Started' }
    @{ Name = 'Row menu for groups'; Do = 'menuFor'; Arg = $count, 'More options'; Expect = '=Groups…' }
    @{ Name = 'Groups dialog'; Do = 'tap'; Arg = 'Groups…'; Expect = 'Groups for', "=$group" }
    @{ Name = 'Tick the group'; Do = 'tap'; Arg = $group; Expect = "=$group" }
    @{ Name = 'Save the groups'; Do = 'tap'; Arg = 'Save'; Expect = '=108 / 1,000 japa' }
    @{ Name = 'Open the group'; Do = 'tap'; Arg = $group; Expect = 'Active (1)', "=$count" }
    @{ Name = 'Open its count'; Do = 'tap'; Arg = $count; Expect = '=Add one', '=108' }
    @{ Name = 'Reach the goal'; Do = 'tap'; Arg = 'Add one'; Expect = '=109', 'Goal reached' }
    @{ Name = 'Back to the group'; Do = 'back'; Expect = 'Completed (1)' }
    @{ Name = 'Back to list locks the count'; Do = 'back'; Expect = '=109 / 1,000 japa' }
    @{ Name = 'Open the group again'; Do = 'tap'; Arg = $group; Expect = 'Completed (1)' }
    @{ Name = 'Show completed counts'; Do = 'tap'; Arg = '^Completed'; Expect = "=$count", '✓ Completed' }
    @{ Name = 'Finished count is locked'; Do = 'tap'; Arg = $count; Expect = 'this count is locked' }
    @{ Name = 'Its settings'; Do = 'tap'; Arg = 'Settings'; Expect = '=Goal (empty = none)' }
    @{ Name = 'Type a higher goal'; Do = 'type'; Arg = 'Goal (empty = none)', '200'; Expect = '=200' }
    @{ Name = 'A higher goal unlocks it'; Do = 'tap'; Arg = 'Save'; Expect = '=109', '=Add one'; Absent = 'this count is locked' }
    @{ Name = 'Its settings again'; Do = 'tap'; Arg = 'Settings'; Expect = '=Goal (empty = none)' }
    @{ Name = 'Type the goal from before'; Do = 'type'; Arg = 'Goal (empty = none)', '109'; Expect = '=109' }
    @{ Name = 'The goal is reached again'; Do = 'tap'; Arg = 'Save'; Expect = '=109', 'Goal reached' }
    @{ Name = 'Back to the group'; Do = 'back'; Expect = 'Completed (1)' }
    @{ Name = 'Back to list'; Do = 'back'; Expect = '=109 / 1,000 japa' }
    @{ Name = 'Group options for reset'; Do = 'menuFor'; Arg = $group, 'Group options'; Expect = '=Reset all to 0' }
    @{ Name = 'Reset group dialog'; Do = 'tap'; Arg = 'Reset all to 0'; Expect = 'Reset all in', '=Reset all', '=Cancel' }
    @{ Name = 'Reset the group'; Do = 'tap'; Arg = 'Reset all'; Expect = '=0 / 1,000 japa' }
    @{ Name = 'Open the reset group'; Do = 'tap'; Arg = $group; Expect = 'Active (1)', "=$count"; Absent = 'Completed (1)' }
    @{ Name = 'Reset count is unlocked'; Do = 'tap'; Arg = $count; Expect = '=0', '=Add one'; Absent = 'this count is locked' }
    @{ Name = 'And counts again'; Do = 'tap'; Arg = 'Add one'; Expect = '=1' }
    @{ Name = 'Back to the group'; Do = 'back'; Expect = 'Active (1)' }
    @{ Name = 'Back to list'; Do = 'back'; Expect = '=1 / 1,000 japa' }
    @{ Name = 'Group options again'; Do = 'menuFor'; Arg = $group, 'Group options'; Expect = '=Delete' }
    @{ Name = 'Delete group dialog'; Do = 'tap'; Arg = 'Delete'; Expect = 'Keep counts' }
    @{ Name = 'Delete group, keep counts'; Do = 'tap'; Arg = 'Keep counts'; Expect = '=Japa', "=$count"; Absent = ' / 1,000 japa' }

    # A group made from the counter
    @{ Name = 'Open the count'; Do = 'tap'; Arg = $count; Expect = '=1', '=Add one'; Absent = $group }
    @{ Name = 'Groups from its settings'; Do = 'run'; Arg = { Invoke-Taps 'Settings', 'Groups…' }; Expect = 'Groups for', '=+ New group…' }
    @{ Name = 'New group from the counter'; Do = 'tap'; Arg = '+ New group…'; Expect = '=New group', '=Name', 'Target count' }
    @{ Name = 'Type its name'; Do = 'type'; Arg = 'Name', $group; Expect = "=$group" }
    @{ Name = 'Type its target'; Do = 'type'; Arg = 'Target count', '1000'; Expect = '=1000' }
    @{ Name = 'Its form outlasts the app'; Do = 'run'; Arg = { Restore-KilledApp }; Expect = '=New group', "=$group", '=1000'; Timeout = 60 }
    @{ Name = 'Save it: the counter shows it'; Do = 'tap'; Arg = 'Save'; Expect = "=$group · 1 / 1,000 japa", '=Add one'; Absent = '=New group' }
    @{ Name = 'Groups of the count'; Do = 'run'; Arg = { Invoke-Taps 'Settings', 'Groups…' }; Expect = 'Groups for', "=$group" }
    @{ Name = 'Out of the group again'; Do = 'run'; Arg = { Invoke-Taps $group, 'Save' }; Expect = '=1', '=Add one'; Absent = $group }
    @{ Name = 'Back to list'; Do = 'back'; Expect = "=$group", '=0 / 1,000 japa', "=$count" }
    @{ Name = 'Clean up: the group'; Do = 'run'; Arg = { Invoke-Action @{ Do = 'menuFor'; Arg = $group, 'Group options' }; Invoke-Taps 'Delete', 'Keep counts' }; Expect = "=$count"; Absent = "=$group" }
    @{ Name = 'Clean up: row menu'; Do = 'menuFor'; Arg = $count, 'More options'; Expect = '=Delete' }
    @{ Name = 'Clean up: delete dialog'; Do = 'tap'; Arg = 'Delete'; Expect = '=Cancel' }
    @{ Name = 'Clean up: confirm delete'; Do = 'tap'; Arg = 'Delete'; Expect = "Deleted $lq$count$rq" }
    @{ Name = 'Undo goes away by itself'; Do = 'none'; Absent = '=Undo'; Timeout = 30 }
)
