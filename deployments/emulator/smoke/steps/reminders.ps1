# Part Reminders: the choices for a reminder.

$everyError = 'Choose from 10 minutes to 12 hours.'
$reminders = @(
    $allow
    $start
    @{ Name = 'More screen'; Do = 'tap'; Arg = 'More'; Expect = '=Reminders' }
    @{ Name = 'Reminders, none yet'; Do = 'tap'; Arg = 'Reminders'; Expect = '=Add a reminder'; Absent = '=Remove' }
    @{ Name = 'Add a reminder'; Do = 'run'; Arg = { Invoke-Taps 'Add a reminder', 'OK' }; Expect = '=6:00 AM', '=Remove'; Checked = 'Monday', 'Sunday' }
    @{ Name = 'A day off moves the alarm'; Do = 'run'; Arg = { Test-ReminderDayOff } }
    @{ Name = 'Repeat it'; Do = 'switch'; Arg = 'Repeat during the day', $true; Expect = 'Times a day: 16, only from 6:00 AM to 9:00 PM' }
    @{ Name = 'One minute is too often'; Do = 'tap'; Arg = 'min'; Expect = "=$everyError"; Checked = 'min' }
    @{ Name = 'Every 45 minutes'; Do = 'fill'; Arg = 'Every', '45'; Expect = 'Times a day: 21, only from 6:00 AM to 9:00 PM'; Absent = $everyError }
    @{ Name = 'Every 5 is refused'; Do = 'fill'; Arg = 'Every', '5'; Expect = "=$everyError", 'Times a day: 21, only from' }
    @{ Name = 'Until when'; Do = 'tap'; Arg = 'Until'; Expect = '=Reminder time', '=AM' }
    @{ Name = 'Before it starts'; Do = 'run'; Arg = { Invoke-Taps 'AM', "5 o'clock", 'OK' }; Expect = '=Choose a time after 6:00 AM.', '=9:00 PM', 'Times a day: 21, only from 6:00 AM to 9:00 PM' }
    @{ Name = 'Clean up: remove it'; Do = 'tap'; Arg = 'Remove'; Expect = '=Add a reminder'; Absent = '=Remove' }
    @{ Name = 'Its alarm is gone'; Do = 'run'; Arg = { $null = Wait-For 'the alarm to go' { -not (Test-ReminderAlarm) } } }
)
