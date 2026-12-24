# Part Sankalpa: vows.

$daysError = 'Enter a number from 1 to 365.'
$intention = 'For peace'
$vow = 'Morning practice'
$sankalpa = @(
    $allow
    $start
    @{ Name = 'No sankalpa yet'; Do = 'tap'; Arg = 'Sankalpa'; Expect = 'A sankalpa is a vow', '=New sankalpa'; Absent = '=Today', '=History' }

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
    @{ Name = 'Begin'; Do = 'tap'; Arg = 'Begin today'; Expect = '=0 of 2 done', "=$vow", '=Sankalpas', '=History'; Checked = 'Today'; Unchecked = 'Light the lamp', 'Read one shloka'; Absent = "=$intention", '=Show yesterday' }
    @{ Name = 'Active ones'; Do = 'tap'; Arg = 'Sankalpas'; Expect = "=$vow", '=Day 1 of 40'; Checked = 'Sankalpas'; Absent = '=Light the lamp', "=$intention", '=End early' }
    @{ Name = 'Open it'; Do = 'tap'; Arg = $vow; Expect = "=$intention", '=• Light the lamp', '=Kept: 0 · Missed: 0', 'Last day: ', '=End early' }
    @{ Name = 'Close it'; Do = 'tap'; Arg = $vow; Expect = '=Day 1 of 40'; Absent = "=$intention", '=End early' }
    @{ Name = 'No history yet'; Do = 'tap'; Arg = 'History'; Expect = 'Completed and ended sankalpas'; Absent = "=$vow" }

    # Its reminder
    @{ Name = 'Reminders, none yet'; Do = 'run'; Arg = { Invoke-Path '<', 'More', 'Reminders' }; Expect = '=Add a reminder'; Absent = '=Remove' }
    @{ Name = 'Add one'; Do = 'run'; Arg = { Invoke-Taps 'Add a reminder', 'OK', 'For: Any japa' }; Expect = '=Remind me of', "=$vow" }
    @{ Name = 'For the sankalpa'; Do = 'run'; Arg = { Invoke-Taps $vow, 'Save' }; Expect = "=For: $vow"; Absent = '=Remind me of', '=Save' }
    @{ Name = 'Its alarm shows it'; Do = 'run'; Arg = { Invoke-ReminderAlarm; Adb shell cmd statusbar expand-notifications }; Expect = '=Your sankalpa today' }
    @{ Name = 'Tap it opens the app'; Do = 'tap'; Arg = 'Your sankalpa today'; Expect = '=Add a reminder' }
    @{ Name = 'Notification is gone'; Do = 'run'; Arg = { $null = Wait-For 'the notification to go' { -not (Test-ReminderShown) } } }

    # Keeping the day
    @{ Name = 'One of two done'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Sankalpa', 'Light the lamp' }; Expect = '=1 of 2 done', '=Done'; Checked = 'Light the lamp'; Unchecked = 'Read one shloka' }
    @{ Name = 'Both done'; Do = 'tap'; Arg = 'Read one shloka'; Expect = '=Today: kept ✓'; Checked = 'Light the lamp', 'Read one shloka'; Absent = '=Done' }
    @{ Name = 'Untick one'; Do = 'tap'; Arg = 'Light the lamp'; Expect = '=1 of 2 done'; Unchecked = 'Light the lamp' }
    @{ Name = 'Tick it again'; Do = 'tap'; Arg = 'Light the lamp'; Expect = '=Today: kept ✓' }
    @{ Name = 'No reminder on a kept day'; Do = 'run'; Arg = { Invoke-ReminderAlarm -LeftOut } }

    # Backup, ending it, and restoring
    @{ Name = 'Back up'; Do = 'run'; Arg = { Invoke-Path '<', 'More', 'Back up and restore'; Save-BackupFile }; Expect = '=Backup saved.' }
    @{ Name = 'End early'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Sankalpa', 'Sankalpas', $vow, 'End early' }; Expect = '=Sankalpa ended', '=Undo', 'A sankalpa is a vow'; Absent = '=End early', "=$vow" }
    @{ Name = 'Undo makes it active again'; Do = 'tap'; Arg = 'Undo'; Expect = "=$vow", '=Day 1 of 40'; Absent = '=Undo' }
    @{ Name = 'Its ticks are back'; Do = 'tap'; Arg = 'Today'; Expect = '=Today: kept ✓' }
    @{ Name = 'End it again'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Sankalpa', 'Sankalpas', $vow, 'End early', 'History' }; Expect = "=$vow", '=Ended' }
    @{ Name = 'Open the past one'; Do = 'tap'; Arg = $vow; Expect = '=Every day for 40 days:', '=Kept: 1 · Missed: 0', '=Remove'; Absent = '=Share' }
    @{ Name = 'Its reminder is over'; Do = 'run'; Arg = { Invoke-Path '<', 'More', 'Reminders' }; Expect = '=For: a sankalpa that has ended', 'come any more' }
    @{ Name = 'And shows nothing'; Do = 'run'; Arg = { Invoke-ReminderAlarm -LeftOut } }
    @{ Name = 'Remove the reminder'; Do = 'run'; Arg = { Invoke-Taps '6:00 AM', 'Remove' }; Expect = '=Add a reminder'; Absent = '=Remove' }
    @{ Name = 'Pick the backup'; Do = 'run'; Arg = { Invoke-Path '<', 'Back up and restore'; Open-BackupFile }; Expect = '=Replace everything?' }
    @{ Name = 'Restore it'; Do = 'tap'; Arg = 'Replace'; Expect = '=Backup restored.' }
    @{ Name = 'The sankalpa is active again, with its ticks'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Sankalpa' }; Expect = '=Today: kept ✓'; Checked = 'Light the lamp', 'Read one shloka' }
    @{ Name = 'End it'; Do = 'run'; Arg = { Invoke-Taps 'Sankalpas', $vow, 'End early', 'History' }; Expect = "=$vow", '=Ended' }
    @{ Name = 'Remove it'; Do = 'run'; Arg = { Invoke-Taps $vow, 'Remove' }; Expect = '=Sankalpa removed', 'A sankalpa is a vow'; Absent = '=History' }
    @{ Name = 'Undo brings it back'; Do = 'tap'; Arg = 'Undo'; Expect = '=Ended', "=$vow"; Checked = 'History' }
    @{ Name = 'Clean up: remove it'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Sankalpa', 'History', $vow, 'Remove' }; Expect = 'A sankalpa is a vow'; Absent = '=History' }
)
