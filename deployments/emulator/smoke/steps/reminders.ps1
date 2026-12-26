# Part Reminders: the choices for a reminder.

$everyError = 'Choose from 10 minutes to 12 hours.'
$reminders = @(
    $allow
    # Before the start, because Android closes the app when this changes.
    @{ Name = 'Take exact alarms away'; Do = 'run'; Arg = { Disable-ExactAlarms } }
    $start
    @{ Name = 'More screen'; Do = 'tap'; Arg = 'More'; Expect = '=Reminders' }
    @{ Name = 'Reminders, none yet'; Do = 'tap'; Arg = 'Reminders'; Expect = '=Add a reminder', 'Get a gentle reminder'; Absent = '=Remove', 'a little late' }
    @{ Name = 'Add a reminder'; Do = 'run'; Arg = { Invoke-Taps 'Add a reminder', 'OK' }; Expect = '=6:00 AM', '=Remove', '=Save', '=Cancel', 'a little late'; Checked = 'Monday', 'Sunday' }
    @{ Name = 'A day off moves the alarm'; Do = 'run'; Arg = { Test-ReminderDayOff } }
    @{ Name = 'Open it again'; Do = 'tap'; Arg = '6:00 AM'; Expect = '=Save' }
    @{ Name = 'Repeat it'; Do = 'switch'; Arg = 'Repeat during the day', $true; Expect = '=16 times a day, from 6:00 AM to 9:00 PM' }
    @{ Name = 'One minute is too often'; Do = 'tap'; Arg = 'min'; Expect = "=$everyError"; Checked = 'min' }
    @{ Name = 'Every 45 minutes'; Do = 'fill'; Arg = 'Every', '45'; Expect = '=21 times a day, from 6:00 AM to 9:00 PM'; Absent = $everyError }
    @{ Name = 'Every 5 is refused'; Do = 'fill'; Arg = 'Every', '5'; Expect = "=$everyError", '=21 times a day, from 6:00 AM to 9:00 PM' }
    @{ Name = 'Until when'; Do = 'tap'; Arg = 'Until'; Expect = '=Reminder time', '=AM' }
    @{ Name = 'Before it starts'; Do = 'run'; Arg = { Invoke-Taps 'AM', "5 o'clock", 'OK' }; Expect = '=Choose a time after 6:00 AM.', '=9:00 PM', '=21 times a day, from 6:00 AM to 9:00 PM' }
    @{ Name = 'Another needs a save first'; Do = 'tap'; Arg = 'Add a reminder'; Expect = '=Save or cancel your changes first.'; Absent = '=Reminder time' }
    @{ Name = 'Cancel drops the changes'; Do = 'tap'; Arg = 'Cancel'; Expect = '=6:00 AM'; Absent = '=Save', 'times a day' }
    @{ Name = 'Remove it'; Do = 'run'; Arg = { Invoke-Taps '6:00 AM', 'Remove' }; Expect = '=Reminder removed', 'Get a gentle reminder'; Absent = '=6:00 AM' }
    @{ Name = 'Undo brings it back'; Do = 'tap'; Arg = 'Undo'; Expect = '=6:00 AM'; Absent = '=Every day', '=Remove' }
    @{ Name = 'Clean up: remove it'; Do = 'run'; Arg = { Invoke-Taps '6:00 AM', 'Remove' }; Expect = 'Get a gentle reminder'; Absent = '=Remove', '=6:00 AM' }
    @{ Name = 'Its alarm is gone'; Do = 'run'; Arg = { $null = Wait-For 'the alarm to go' { -not (Test-ReminderAlarm) } } }
)
