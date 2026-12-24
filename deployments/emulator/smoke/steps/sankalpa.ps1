# Part Sankalpa: vows.

$daysError = 'Enter a number from 1 to 365.'
$intention = 'For peace'
$vow = 'Morning practice'
$sankalpa = @(
    $allow
    $start
    @{ Name = 'No sankalpa yet'; Do = 'tap'; Arg = 'Sankalpa'; Expect = 'A sankalpa is a vow', '=New sankalpa'; Absent = '=End early', '=Past' }

    # Making one
    @{ Name = 'New sankalpa'; Do = 'tap'; Arg = 'New sankalpa'; Expect = '=Name', '=Action 1', '=Add an action'; Checked = '21 days'; Disabled = 'Begin today'; Absent = '=Action 2' }
    @{ Name = 'Name'; Do = 'fill'; Arg = 'Name', $vow; Expect = "=$vow"; Disabled = 'Begin today' }
    @{ Name = 'First action'; Do = 'fill'; Arg = 'Action 1', 'Light the lamp'; Expect = '=Light the lamp'; Enabled = 'Begin today' }
    @{ Name = 'Add an action'; Do = 'tap'; Arg = 'Add an action'; Expect = '=Action 2', '=Remove action 1', '=Remove action 2'; Absent = $signs }
    @{ Name = 'Remove the second action'; Do = 'tap'; Arg = 'Remove action 2'; Expect = '=Light the lamp'; Absent = '=Action 2', '=Remove action 1' }
    @{ Name = 'Add it again'; Do = 'tap'; Arg = 'Add an action'; Expect = '=Action 2' }
    @{ Name = 'Second action'; Do = 'fill'; Arg = 'Action 2', 'Read one shloka'; Expect = '=Read one shloka'; Enabled = 'Begin today' }
    @{ Name = 'Own length'; Do = 'fill'; Arg = 'Days', '33'; Expect = '=33'; Unchecked = '21 days', '40 days', '108 days'; Enabled = 'Begin today' }
    @{ Name = 'No days'; Do = 'fill'; Arg = 'Days', '0'; Expect = "=$daysError"; Disabled = 'Begin today' }
    @{ Name = 'Too many days'; Do = 'fill'; Arg = 'Days', '366'; Expect = "=$daysError"; Disabled = 'Begin today' }
    @{ Name = '40 days'; Do = 'tap'; Arg = '40 days'; Expect = '=40'; Checked = '40 days'; Enabled = 'Begin today'; Absent = $daysError }
    @{ Name = 'Intention'; Do = 'fill'; Arg = 'Intention', $intention; Expect = "=$intention"; Enabled = 'Begin today' }
    @{ Name = 'Begin'; Do = 'tap'; Arg = 'Begin today'; Expect = "=$vow", "=$intention", '=Day 1 of 40', '=Today', '=Kept: 0 · Missed: 0'; Unchecked = 'Light the lamp', 'Read one shloka'; Absent = '=Show yesterday' }

    # Its reminder
    @{ Name = 'Reminders, none yet'; Do = 'run'; Arg = { Invoke-Path '<', 'More', 'Reminders' }; Expect = '=Add a reminder'; Absent = '=Remove' }
    @{ Name = 'Add one'; Do = 'run'; Arg = { Invoke-Taps 'Add a reminder', 'OK', 'For: Any japa' }; Expect = '=Remind me of', "=$vow" }
    @{ Name = 'For the sankalpa'; Do = 'run'; Arg = { Invoke-Taps $vow, 'Save' }; Expect = "=For: $vow"; Absent = '=Remind me of', '=Save' }
    @{ Name = 'Its alarm shows it'; Do = 'run'; Arg = { Invoke-ReminderAlarm; Adb shell cmd statusbar expand-notifications }; Expect = '=Your sankalpa today' }
    @{ Name = 'Tap it opens the app'; Do = 'tap'; Arg = 'Your sankalpa today'; Expect = '=Add a reminder' }
    @{ Name = 'Notification is gone'; Do = 'run'; Arg = { $null = Wait-For 'the notification to go' { -not (Test-ReminderShown) } } }

    # Keeping the day
    @{ Name = 'One of two done'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Sankalpa', 'Light the lamp' }; Expect = '=Today', '=Kept: 0 · Missed: 0'; Checked = 'Light the lamp'; Unchecked = 'Read one shloka' }
    @{ Name = 'Both done'; Do = 'tap'; Arg = 'Read one shloka'; Expect = '=Today: kept ✓', '=Kept: 1 · Missed: 0'; Checked = 'Read one shloka' }
    @{ Name = 'Untick one'; Do = 'tap'; Arg = 'Light the lamp'; Expect = '=Today', '=Kept: 0 · Missed: 0'; Unchecked = 'Light the lamp' }
    @{ Name = 'Tick it again'; Do = 'tap'; Arg = 'Light the lamp'; Expect = '=Today: kept ✓', '=Kept: 1 · Missed: 0' }
    @{ Name = 'No reminder on a kept day'; Do = 'run'; Arg = { Invoke-ReminderAlarm -LeftOut } }

    # Backup, ending it, and restoring
    @{ Name = 'Back up'; Do = 'run'; Arg = { Invoke-Path '<', 'More', 'Back up and restore'; Save-BackupFile }; Expect = '=Backup saved.' }
    @{ Name = 'End early asks'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Sankalpa', 'End early' }; Expect = '=End this sankalpa?' }
    @{ Name = 'Cancel keeps it'; Do = 'tap'; Arg = 'Cancel'; Expect = '=Day 1 of 40'; Absent = '=End this sankalpa?', '=Past' }
    @{ Name = 'End early'; Do = 'run'; Arg = { Confirm-Tap 'End early' 'End this sankalpa?' }; Expect = '=Past', '=Ended', '=Every day for 40 days:', '=Kept: 1 · Missed: 0' }
    @{ Name = 'Its reminder is over'; Do = 'run'; Arg = { Invoke-Path '<', 'More', 'Reminders' }; Expect = '=For: a sankalpa that has ended', 'come any more' }
    @{ Name = 'And shows nothing'; Do = 'run'; Arg = { Invoke-ReminderAlarm -LeftOut } }
    @{ Name = 'Remove the reminder'; Do = 'run'; Arg = { Invoke-Taps '6:00 AM', 'Remove' }; Expect = '=Add a reminder'; Absent = '=Remove' }
    @{ Name = 'Pick the backup'; Do = 'run'; Arg = { Invoke-Path '<', 'Back up and restore'; Open-BackupFile }; Expect = '=Replace everything?' }
    @{ Name = 'Restore it'; Do = 'tap'; Arg = 'Replace'; Expect = '=Backup restored.' }
    @{ Name = 'The sankalpa is active again'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Sankalpa' }; Expect = "=$intention", '=Day 1 of 40', '=Today: kept ✓'; Checked = 'Light the lamp', 'Read one shloka'; Absent = '=Past' }
    @{ Name = 'End it'; Do = 'run'; Arg = { Confirm-Tap 'End early' 'End this sankalpa?' }; Expect = '=Ended'; Absent = '=End early' }
    @{ Name = 'Clean up: remove it'; Do = 'run'; Arg = { Confirm-Tap 'Remove' 'Remove this sankalpa?' }; Expect = 'A sankalpa is a vow'; Absent = '=Past' }
)
