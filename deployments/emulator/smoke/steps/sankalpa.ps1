# Part Sankalpa: vows.

$daysError = 'Enter a number from 1 to 365.'
$intention = 'For peace'
$vow = 'Morning practice'

# From the page to its form, filled in from the top. It ends on How often? with its choices tapped. A number has no
# action.
function Open-SankalpaForm([string]$name, [string]$action, [string[]]$choices) {
    Invoke-Taps 'New sankalpa'
    Invoke-Action @{ Do = 'fill'; Arg = 'Name', $name }
    if ($action) {
        Invoke-Taps 'Actions'
        Invoke-Action @{ Do = 'fill'; Arg = 'Action 1', $action }
        Invoke-Taps 'Done'
    }
    Invoke-Taps 'How often?'
    Invoke-Taps $choices
}

# Picks tomorrow in the open calendar, which shows this month.
function Select-Tomorrow {
    $tomorrow = (Get-Date).AddDays(1)
    if ($tomorrow.Day -eq 1) { Invoke-Taps 'Change to next month' }
    Invoke-Taps $tomorrow.ToString('dddd, MMMM d, yyyy', [cultureinfo]'en-US'), 'OK'
}

$sankalpa = @(
    $allow
    $start
    @{ Name = 'No sankalpa yet'; Do = 'tap'; Arg = 'Sankalpa'; Expect = 'A sankalpa is a vow', '=New sankalpa'; Absent = '=Today', '=History' }

    # Making one
    @{ Name = 'New sankalpa'; Do = 'tap'; Arg = 'New sankalpa'; Expect = '=Name', '=Intention', '=Actions', '=Not filled in yet', '=How often?', '=Every day · 21 days'; Disabled = 'Begin today'; Absent = '=Action 1', '=Length', '=Done' }
    @{ Name = 'Name'; Do = 'fill'; Arg = 'Name', $vow; Expect = "=$vow"; Disabled = 'Begin today' }
    @{ Name = 'Intention'; Do = 'fill'; Arg = 'Intention', $intention; Expect = "=$intention"; Disabled = 'Begin today' }
    @{ Name = 'Open the actions'; Do = 'tap'; Arg = 'Actions'; Expect = '=Action 1', '=Add an action', '=Done'; Absent = '=Action 2', '=Remove action 1' }
    @{ Name = 'First action'; Do = 'fill'; Arg = 'Action 1', 'Light the lamp'; Expect = '=Light the lamp' }
    @{ Name = 'Add an action'; Do = 'tap'; Arg = 'Add an action'; Expect = '=Action 2', '=Remove action 1', '=Remove action 2'; Absent = $signs }
    @{ Name = 'Remove the second action'; Do = 'tap'; Arg = 'Remove action 2'; Expect = '=Light the lamp'; Absent = '=Action 2', '=Remove action 1' }
    @{ Name = 'Add it again'; Do = 'tap'; Arg = 'Add an action'; Expect = '=Action 2' }
    @{ Name = 'Second action'; Do = 'fill'; Arg = 'Action 2', 'Read one shloka'; Expect = '=Read one shloka' }
    @{ Name = 'Actions done'; Do = 'tap'; Arg = 'Done'; Expect = '=Light the lamp, Read one shloka'; Enabled = 'Begin today'; Absent = '=Action 1', '=Not filled in yet' }
    @{ Name = 'How often'; Do = 'tap'; Arg = 'How often?'; Expect = '=Length', '=First day'; Checked = 'Day', '21 days'; Absent = 'Every day ·' }
    @{ Name = 'Own length'; Do = 'fill'; Arg = 'Days', '33'; Expect = '=33'; Unchecked = '21 days', '40 days', '108 days' }
    @{ Name = 'No days'; Do = 'fill'; Arg = 'Days', '0'; Expect = "=$daysError" }
    @{ Name = 'Too many days'; Do = 'fill'; Arg = 'Days', '366'; Expect = "=$daysError" }
    @{ Name = 'Not with too many'; Do = 'tap'; Arg = 'Done'; Expect = '=Not filled in yet'; Disabled = 'Begin today'; Absent = '=Length' }
    @{ Name = '40 days'; Do = 'run'; Arg = { Invoke-Taps 'How often?', '40 days' }; Expect = '=40'; Checked = '40 days'; Absent = $daysError }
    @{ Name = 'Back keeps it'; Do = 'back'; Expect = '=Every day · 40 days', "=$vow"; Enabled = 'Begin today'; Absent = '=Length' }
    @{ Name = 'Begin'; Do = 'tap'; Arg = 'Begin today'; Expect = '=0 of 2 done', "=$vow", '=Sankalpas', '=History'; Checked = 'Today'; Unchecked = 'Light the lamp', 'Read one shloka'; Absent = "=$intention", '=Show yesterday' }
    @{ Name = 'Active ones'; Do = 'tap'; Arg = 'Sankalpas'; Expect = "=$vow", '=Day 1 of 40'; Checked = 'Sankalpas'; Absent = '=Light the lamp', "=$intention", '=End early' }
    @{ Name = 'Open it'; Do = 'tap'; Arg = $vow; Expect = "=$intention", '=• Light the lamp', '=Kept: 0 · Missed: 0', 'Last day: ', '=End early' }
    # Editing it, with another action for a moment
    @{ Name = 'Edit'; Do = 'tap'; Arg = 'Edit'; Expect = '=Edit sankalpa', "=$vow", "=$intention", '=Light the lamp, Read one shloka', '=Every day · 40 days'; Enabled = 'Save'; Absent = '=Begin today' }
    @{ Name = 'Another name and action'; Do = 'run'; Arg = { Invoke-Action @{ Do = 'fill'; Arg = 'Name', 'Evening practice' }; Invoke-Taps 'Actions', 'Add an action'; Invoke-Action @{ Do = 'fill'; Arg = 'Action 3', 'Walk' }; Invoke-Taps 'Done' }; Expect = '=Light the lamp, Read one shloka, Walk'; Enabled = 'Save' }
    @{ Name = 'Save it'; Do = 'tap'; Arg = 'Save'; Expect = '=Evening practice', '=• Walk', '=Day 1 of 40'; Absent = "=$vow" }
    @{ Name = 'Another rhythm begins again'; Do = 'run'; Arg = { Invoke-Taps 'Edit', 'How often?', 'Week' }; Expect = 'This begins the sankalpa again' }
    @{ Name = 'Leaving keeps it as it was'; Do = 'run'; Arg = { Invoke-Path 'Done', '<' }; Expect = '=Evening practice', '=Day 1 of 40' }
    @{ Name = 'Edit it back'; Do = 'run'; Arg = { Invoke-Taps 'Edit'; Invoke-Action @{ Do = 'fill'; Arg = 'Name', $vow }; Invoke-Taps 'Actions', 'Remove action 3', 'Done', 'Save' }; Expect = "=$vow", '=• Read one shloka'; Absent = '=• Walk', '=Evening practice' }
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

    # Every week, on the weekday it is made
    @{ Name = 'Weekly'; Do = 'run'; Arg = { Open-SankalpaForm 'Weekly fast' 'Fast' 'Week' }; Expect = '=On these days', '=Weeks'; Checked = 'Week', '8 weeks'; Absent = '=21 days' }
    @{ Name = 'Too many weeks'; Do = 'fill'; Arg = 'Weeks', '53'; Expect = '=Enter a number from 1 to 52.' }
    @{ Name = '16 weeks'; Do = 'tap'; Arg = '16 weeks'; Checked = '16 weeks'; Absent = 'Enter a number' }
    @{ Name = 'Begin the weekly one'; Do = 'run'; Arg = { Invoke-Taps 'Done', 'Begin today' }; Expect = '=0 of 1 done', '=Weekly fast'; Unchecked = 'Fast' }
    @{ Name = 'Tick it'; Do = 'tap'; Arg = 'Fast'; Expect = '=Today: kept ✓'; Checked = 'Fast' }
    @{ Name = 'Its week'; Do = 'tap'; Arg = 'Sankalpas'; Expect = '=Week 1 of 16' }

    # Every month
    @{ Name = 'Monthly'; Do = 'run'; Arg = { Open-SankalpaForm 'Temple' 'Visit the temple' 'Month' }; Expect = '=On which day?', '=Months'; Checked = 'Any day', '3 months'; Absent = '=Day of the month' }
    @{ Name = 'On the 32nd'; Do = 'run'; Arg = { Invoke-Taps 'Set date'; Invoke-Action @{ Do = 'fill'; Arg = 'Day of the month', '32' } }; Expect = '=Enter a number from 1 to 31.' }
    @{ Name = 'On any day'; Do = 'tap'; Arg = 'Any day'; Checked = 'Any day'; Absent = 'Enter a number' }
    @{ Name = 'Begin the monthly one'; Do = 'run'; Arg = { Invoke-Taps 'Done', 'Begin today' }; Expect = '=Temple'; Unchecked = 'Visit the temple' }
    @{ Name = 'Its month'; Do = 'tap'; Arg = 'Sankalpas'; Expect = '=Month 1 of 3', '=Week 1 of 16' }

    # One that starts later can be removed, but there is nothing to end
    @{ Name = 'Starts tomorrow'; Do = 'run'; Arg = { Open-SankalpaForm 'New path' 'Walk' 'Day'; Invoke-Taps 'First day'; Select-Tomorrow; Invoke-Taps 'Done' }; Expect = 'Every day · 21 days · Starts '; Enabled = 'Save'; Absent = '=Begin today' }
    @{ Name = 'It asks for nothing yet'; Do = 'tap'; Arg = 'Save'; Expect = '=Today'; Absent = '=Walk' }
    @{ Name = 'Open the later one'; Do = 'run'; Arg = { Invoke-Taps 'Sankalpas', 'New path' }; Expect = 'Starts ', '=• Walk', '=Remove'; Absent = '=End early' }
    @{ Name = 'Remove it before it starts'; Do = 'tap'; Arg = 'Remove'; Expect = '=Sankalpa removed', '=Undo'; Absent = '=New path' }

    # Once, by a date
    @{ Name = 'By a date'; Do = 'run'; Arg = { Open-SankalpaForm 'Donation' 'Give to the temple' 'By a date' }; Expect = '=What is the target?', '=Last day', '=Choose'; Checked = 'To do once'; Absent = '=Length', '=Start again after a miss' }
    @{ Name = 'Pick today'; Do = 'run'; Arg = { Invoke-Taps 'Last day', '^Today, ', 'OK' }; Expect = '=1 day'; Absent = '=Choose', '=OK' }
    @{ Name = 'Begin it'; Do = 'run'; Arg = { Invoke-Taps 'Done', 'Begin today' }; Expect = '=Donation'; Unchecked = 'Give to the temple' }

    # A number that is added by hand
    @{ Name = 'A number'; Do = 'run'; Arg = { Open-SankalpaForm 'Gita' '' 'By a date', 'A number' }; Expect = '=How many', '=Of what'; Absent = '=Action 1' }
    @{ Name = '10 verses today'; Do = 'run'; Arg = { Invoke-Action @{ Do = 'fill'; Arg = 'How many', '10' }; Invoke-Action @{ Do = 'fill'; Arg = 'Of what', 'verses' }; Invoke-Taps 'Last day', '^Today, ', 'OK' }; Expect = '=About 10 a day' }
    @{ Name = 'Begin the number'; Do = 'run'; Arg = { Invoke-Taps 'Done', 'Begin today' }; Expect = '=Numbers', '=0 of 10 verses' }
    @{ Name = 'Add 4'; Do = 'run'; Arg = { Invoke-Taps 'Add to Gita'; Invoke-Action @{ Do = 'type'; Arg = 'verses', '4' }; Invoke-Taps 'Add' }; Expect = '=4 of 10 verses'; Absent = '=Add verses' }
    @{ Name = 'Open it'; Do = 'run'; Arg = { Invoke-Taps 'Sankalpas', 'Gita' }; Expect = '=40%', '=6 left · about 6 a day' }
    @{ Name = 'Correct it to 10'; Do = 'run'; Arg = { Invoke-Tap (Get-Screen | Where-Object { $_.Text -ceq 'Today' } | Select-Object -Last 1); Invoke-Action @{ Do = 'type'; Arg = 'verses', '10' }; Invoke-Taps 'Save' }; Expect = '=100%', '=10 of 10 verses', 'All done' }
    @{ Name = 'It is in the history next time'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Sankalpa', 'History' }; Expect = '=Gita', '=Complete ✓', 'Done on ', '=10 of 10 verses'; Absent = '=Temple' }

    # A number of japa that counts by itself
    @{ Name = 'Of japa'; Do = 'run'; Arg = { Open-SankalpaForm 'One mala' '' 'By a date', 'A number', 'Add my japa by itself' }; Expect = '=How many'; Absent = '=Of what' }
    @{ Name = '108 today'; Do = 'run'; Arg = { Invoke-Action @{ Do = 'fill'; Arg = 'How many', '108' }; Invoke-Taps 'Last day', '^Today, ', 'OK', 'Done', 'Begin today' }; Expect = '=0 of 108 japa', '=About 108 a day'; Absent = '=Add to One mala' }
    @{ Name = 'Count one'; Do = 'run'; Arg = { Restart-App; Add-CountedCount; Invoke-Taps 'Sankalpa' }; Expect = '=1 of 108 japa', '=About 107 a day' }
    @{ Name = 'Edit it to names'; Do = 'run'; Arg = { Invoke-Taps 'Sankalpas', 'One mala', 'Edit', 'How often?', 'Add my japa by itself'; Invoke-Action @{ Do = 'fill'; Arg = 'Of what', 'names' }; Invoke-Taps 'Done', 'Save' }; Expect = '=1 of 108 names' }
    @{ Name = 'Back to japa, counted once'; Do = 'run'; Arg = { Invoke-Taps 'Edit', 'How often?', 'Add my japa by itself', 'Done', 'Save' }; Expect = '=1 of 108 japa'; Absent = '=2 of 108 japa', '=1 of 108 names' }
)
