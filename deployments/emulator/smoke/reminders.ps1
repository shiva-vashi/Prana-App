# Reminders: their alarm, which only root may fire, and their notification.
# smoke-test.ps1 loads this file; it does nothing by itself.

$receiver = "$pkg/com.shivavashi.prana.reminder.ReminderReceiver"

# Only a pending alarm has its tag on a line of its own; removed ones stay in the report's history.
function Test-ReminderAlarm { (Adb shell dumpsys alarm | Out-String) -match "(?m)^\s*tag=\*walarm\*:$([regex]::Escape($receiver))" }

function Test-ReminderShown {
    (Adb shell dumpsys notification | Out-String) -match "NotificationRecord\([^\n]*pkg=$([regex]::Escape($pkg)) "
}

# Whether Prana may set exact alarms. The mode of the app's uid goes over the one a person chose, so that one stays as it was.
$exactAlarms = 'SCHEDULE_EXACT_ALARM'
function Get-ExactAlarmsMode {
    if ((Adb shell appops get $pkg $exactAlarms | Out-String) -match "Uid mode: ${exactAlarms}: (\w+)") { $Matches[1] } else { 'default' }
}

# The note that reminders can be late shows only without them.
function Disable-ExactAlarms {
    $script:exactBefore = Get-ExactAlarmsMode
    Adb shell appops set --uid $pkg $exactAlarms deny
}

function Restore-ExactAlarms {
    if ($script:exactBefore) { Adb shell appops set --uid $pkg $exactAlarms $script:exactBefore }
}

# Android's permission dialog ignores a tap that comes too soon after it opens, so tap until it closes.
# Only for that one: a tap that Prana ignores must fail the test.
function Invoke-SystemTap([string]$label) {
    $null = Wait-Node $label
    $null = Wait-For "'$label' to go away" {
        $node = Find-Node @(Get-Screen) $label
        if ($node) { Invoke-Tap $node; Start-Sleep -Milliseconds 400 }
        -not $node
    }
}

# When the pending alarm is due.
function Get-ReminderAlarmTime {
    $report = Adb shell dumpsys alarm | Out-String
    if ($report -match "(?m)^\s*tag=\*walarm\*:$([regex]::Escape($receiver))\s*\n[^\n]*origWhen=(\d{4}-\d\d-\d\d \d\d:\d\d)") {
        [datetime]::ParseExact($Matches[1], 'yyyy-MM-dd HH:mm', [cultureinfo]::InvariantCulture)
    }
}

# Turns off the weekday the alarm is due on, which must move it to the day after.
function Test-ReminderDayOff {
    $before = Wait-For 'the reminder alarm' { Get-ReminderAlarmTime }
    Invoke-Taps "$($before.DayOfWeek)", 'Save'
    $null = Wait-For "the alarm to skip $($before.DayOfWeek)" { (Get-ReminderAlarmTime) -eq $before.AddDays(1) }
}

# Fires the alarm's broadcast now, instead of waiting until the reminder's time.
# Prana shows none while it is open, so it is left before, except with -InUse.
# With -LeftOut it must show nothing; `am broadcast` returns when the app is done with it.
function Invoke-ReminderAlarm([switch]$LeftOut, [switch]$InUse) {
    if (-not $InUse) { Exit-App }
    Adb root | Out-Null
    try {
        $null = Wait-For 'adb to run as root (needs a google_apis image)' { "$(Adb shell id -u 2>$null)".Trim() -eq '0' }
        # The alarm names its reminder; the newest one is this run's.
        $id = "$(Adb shell "sqlite3 /data/data/$pkg/databases/prana.db 'SELECT max(id) FROM reminderEntity'")".Trim()
        Adb shell am broadcast -n $receiver --el reminder_id $id | Out-Null
        if ($LeftOut) {
            if (Test-ReminderShown) { throw 'the reminder was shown, but should be left out' }
        } else {
            $null = Wait-For 'the reminder notification' { Test-ReminderShown }
        }
    } finally { $script:isRoot = $true }
    # Back on the page it was on; a notification that was shown is tapped to get there.
    if ($LeftOut -and -not $InUse) { Open-App }
}

# Going back restarts adb, so it is done once, at the end of the run.
function Exit-Root {
    if (-not $script:isRoot) { return }
    Adb unroot | Out-Null
    $null = Wait-For 'adb to come back' { "$(Adb shell id -u 2>$null)".Trim() -eq '2000' }
}
