<#
.SYNOPSIS
  Emulator smoke test for Prana: builds the debug app, installs it on the
  prana_pixel emulator, walks every main screen and checks the texts on screen.

.DESCRIPTION
  Runs on the emulator only, never on a phone: every adb call is pinned to the
  emulator's serial. Each step does one action (tap by text or content
  description, back, type text) and then waits for its expected texts, read with
  `uiautomator dump`. A failing step prints the missing texts and saves a
  screenshot to deployments/emulator/out/ (gitignored). After the steps the
  crash log must be empty. The test creates one count ('Smoke Count') and one
  group ('Smoke Group') and deletes both, so the emulator keeps its data.

  It also puts the Gita widget on the home screen (and leaves it there), and
  adds a reminder, fires its alarm and removes it again. Only the
  system may fire the alarm, so that step runs adb as root, which needs a
  'google_apis' image, not a Play Store one.

  It backs up to a file in Downloads, restores it, tries it again damaged, and
  deletes it. The restore replaces the app's data with the backup taken moments
  before, so the emulator's own counts come back. It leaves 'Keep screen on
  while counting' on and 'Count with volume keys' off, their defaults.

.EXAMPLE
  .\deployments\emulator\smoke-test.ps1              # build, install, test
  .\deployments\emulator\smoke-test.ps1 -SkipBuild   # reuse the last debug APK
#>
param(
    [switch]$SkipBuild,
    [string]$Avd = 'prana_pixel',
    [int]$TimeoutSeconds = 8
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot\..\..").Path
$pkg = 'com.shivavashi.prana.dev'
$outDir = Join-Path $PSScriptRoot 'out'

# --- SDK from local.properties (adb is not on PATH) --------------------------
$props = Join-Path $root 'local.properties'
if (-not (Test-Path $props)) { throw 'local.properties not found; open the project in Android Studio once or set sdk.dir.' }
$sdkLine = Get-Content $props | Where-Object { $_ -match '^\s*sdk\.dir\s*=' } | Select-Object -First 1
if (-not $sdkLine) { throw 'sdk.dir is missing from local.properties.' }
$sdk = ($sdkLine -replace '^\s*sdk\.dir\s*=\s*', '') -replace '\\:', ':' -replace '\\\\', '\'
$adbExe = Join-Path $sdk 'platform-tools\adb.exe'
$emulatorExe = Join-Path $sdk 'emulator\emulator.exe'

# --- Find (or start) the emulator; never a physical device --------------------
function Get-EmulatorSerial {
    $lines = & $adbExe devices | Select-Object -Skip 1
    foreach ($l in $lines) {
        if ($l -match '^(emulator-\d+)\s+device$') {
            $name = (& $adbExe -s $Matches[1] emu avd name 2>$null | Select-Object -First 1)
            if ("$name".Trim() -eq $Avd) { return $Matches[1] }
        }
    }
    return $null
}

$serial = Get-EmulatorSerial
if (-not $serial) {
    Write-Host "Starting emulator $Avd..."
    Start-Process -FilePath $emulatorExe -ArgumentList '-avd', $Avd -WindowStyle Minimized | Out-Null
    $deadline = (Get-Date).AddMinutes(3)
    while (-not ($serial = Get-EmulatorSerial)) {
        if ((Get-Date) -gt $deadline) { throw "Emulator $Avd did not appear in adb devices." }
        Start-Sleep -Seconds 2
    }
}
if ($serial -notmatch '^emulator-\d+$') { throw "Refusing to run on '$serial': not an emulator." }

function Adb { & $adbExe -s $serial @args }

$deadline = (Get-Date).AddMinutes(3)
while ((Adb shell getprop sys.boot_completed 2>$null | Out-String).Trim() -ne '1') {
    if ((Get-Date) -gt $deadline) { throw 'Emulator did not finish booting.' }
    Start-Sleep -Seconds 2
}
Write-Host "Emulator $Avd ready ($serial)."

# --- Build, install, launch ---------------------------------------------------
if (-not $SkipBuild) {
    Push-Location $root
    try {
        & .\gradlew.bat :androidApp:assembleDebug
        if ($LASTEXITCODE -ne 0) { throw 'assembleDebug failed.' }
    } finally { Pop-Location }
}
$apk = Join-Path $root 'androidApp\build\outputs\apk\debug\androidApp-debug.apk'
if (-not (Test-Path $apk)) { throw "Debug APK not found: $apk" }
Adb install -r $apk | Out-Host
if ($LASTEXITCODE -ne 0) { throw 'adb install failed.' }
Adb logcat -b crash -c
Adb shell am force-stop $pkg
# Take the notification permission back, so adding a reminder asks for it.
$notifications = 'android.permission.POST_NOTIFICATIONS'
Adb shell pm revoke $pkg $notifications
Adb shell pm clear-permission-flags $pkg $notifications user-set user-fixed
Adb shell monkey -p $pkg -c android.intent.category.LAUNCHER 1 *> $null

# --- Screen reading -----------------------------------------------------------
function Get-Nodes {
    Adb shell uiautomator dump /sdcard/prana-smoke.xml *> $null
    $raw = (Adb shell cat /sdcard/prana-smoke.xml) -join ''
    $start = $raw.IndexOf('<?xml')
    if ($start -lt 0) { return @() }
    try { [xml]$doc = $raw.Substring($start) } catch { return @() }
    foreach ($n in $doc.SelectNodes('//node')) {
        if ($n.bounds -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
            [pscustomobject]@{
                Text = $n.text; Desc = $n.'content-desc'; Id = $n.'resource-id'
                Checkable = $n.checkable -eq 'true'; Checked = $n.checked -eq 'true'
                X1 = [int]$Matches[1]; Y1 = [int]$Matches[2]; X2 = [int]$Matches[3]; Y2 = [int]$Matches[4]
            }
        }
    }
}

# An expectation is a substring of some node's text or content description;
# prefix '=' for an exact match.
function Test-Expect($nodes, [string]$e) {
    foreach ($n in $nodes) {
        foreach ($v in @($n.Text, $n.Desc)) {
            if (-not $v) { continue }
            if ($e.StartsWith('=')) { if ($v -ceq $e.Substring(1)) { return $true } }
            elseif ($v.Contains($e)) { return $true }
        }
    }
    return $false
}

# Exact text or content description; prefix '^' to match the start instead.
function Find-Node($nodes, [string]$label) {
    if ($label.StartsWith('^')) {
        $p = $label.Substring(1)
        return $nodes | Where-Object { ($_.Text -and $_.Text.StartsWith($p)) -or ($_.Desc -and $_.Desc.StartsWith($p)) } | Select-Object -First 1
    }
    $nodes | Where-Object { $_.Text -ceq $label -or $_.Desc -ceq $label } | Select-Object -First 1
}

function Wait-Node([string]$label) {
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    do {
        $node = Find-Node (Get-Nodes) $label
        if ($node) { return $node }
        Start-Sleep -Milliseconds 400
    } while ((Get-Date) -lt $deadline)
    throw "nothing on screen labelled '$label'"
}

function Invoke-Tap($node) {
    Adb shell input tap ([int](($node.X1 + $node.X2) / 2)) ([int](($node.Y1 + $node.Y2) / 2))
}

# Top edge (y) of the on-screen keyboard once it has finished opening, or $null
# if it doesn't open within a few seconds.
function Get-KeyboardTop {
    $deadline = (Get-Date).AddSeconds(3)
    do {
        $win = Adb shell dumpsys window | Out-String
        if ($win -match 'mImeShowing=true' -and $win -match 'type=ime frame=\[\d+,(\d+)\]') { return [int]$Matches[1] }
        Start-Sleep -Milliseconds 250
    } while ((Get-Date) -lt $deadline)
    return $null
}

# Hide the keyboard only if it covers part of the dialog (its buttons, say).
# Back hides it, but a Back that arrives while the keyboard is still opening
# closes the dialog as well and loses the typed text, so: wait until the
# keyboard is fully open, press Back only when needed, then check the field
# is still on screen.
function Hide-KeyboardIfCovering([string]$field) {
    $top = Get-KeyboardTop
    if ($null -eq $top) { return }
    $covered = @(Get-Nodes | Where-Object { ($_.Text -or $_.Desc) -and $_.Y2 -gt $top })
    if (-not $covered.Count) { return }
    Adb shell input keyevent 4
    Start-Sleep -Milliseconds 300
    if (-not (Find-Node (Get-Nodes) $field)) { throw "Back closed the dialog along with the keyboard ('$field' is gone)" }
}

# Runs $test until it returns something, and returns that.
function Wait-For([string]$what, [scriptblock]$test) {
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    do {
        $result = & $test
        if ($result) { return $result }
        Start-Sleep -Milliseconds 400
    } while ((Get-Date) -lt $deadline)
    throw "timed out waiting for $what"
}

# --- Gita widget --------------------------------------------------------------
function Add-Widget {
    $already = 'The widget is already on your home screen.'
    Invoke-Tap (Wait-Node 'Add to home screen')
    # The launcher asks first, unless an earlier run left the widget there.
    $answer = Wait-For 'the launcher to offer the widget' {
        $nodes = @(Get-Nodes)
        if (Find-Node $nodes $already) { 'already there' }
        elseif (Find-Node $nodes 'Cancel') { Find-Node $nodes 'Add to home screen' }
    }
    if ($answer -ne 'already there') { Invoke-Tap $answer }
    $null = Wait-For 'the widget to be placed' {
        (Adb shell dumpsys appwidget | Out-String) -match "(?s)\nWidgets:.*?ComponentInfo\{$([regex]::Escape($pkg))/.*?\nHosts:"
    }
}

function Get-WidgetNodes { @(Get-Nodes | Where-Object { $_.Id -like "${pkg}:id/gita_*" }) }

# Taps a part of the widget, waiting for it: a widget being redrawn is briefly unreadable.
function Invoke-WidgetTap([string]$id) {
    Invoke-Tap (Wait-For "the widget's $id" { Get-WidgetNodes | Where-Object { $_.Id -like "*/$id" } | Select-Object -First 1 })
}

# Goes to the home screen page the widget is on.
function Show-Widget {
    Adb shell input keyevent 3
    Start-Sleep -Milliseconds 800
    Adb shell input keyevent 3   # from any page back to the first
    for ($page = 1; $page -le 5; $page++) {
        Start-Sleep -Milliseconds 800
        if (@(Get-WidgetNodes).Count) { return }
        Adb shell input swipe 900 1100 150 1100 150
    }
    throw 'the widget is not on the first 5 home screen pages'
}

function Get-WidgetVerse { (Get-WidgetNodes | Where-Object { $_.Text } | ForEach-Object { $_.Text }) -join "`n" }

function Test-WidgetRefresh {
    $before = Wait-For 'a verse on the widget' { Get-WidgetVerse }
    Invoke-WidgetTap 'gita_next'
    $null = Wait-For 'another verse on the widget' {
        $now = Get-WidgetVerse
        $now -and $now -cne $before
    }
}

# --- Reminders ----------------------------------------------------------------
$receiver = "$pkg/com.shivavashi.prana.reminder.ReminderReceiver"

# Only a pending alarm has its tag on a line of its own; removed ones stay in the report's history.
function Test-ReminderAlarm { (Adb shell dumpsys alarm | Out-String) -match "(?m)^\s*tag=\*walarm\*:$([regex]::Escape($receiver))" }

function Test-ReminderShown {
    (Adb shell dumpsys notification | Out-String) -match "NotificationRecord\([^\n]*pkg=$([regex]::Escape($pkg)) "
}

# Fires the alarm's broadcast now, instead of waiting until the reminder's time.
function Invoke-ReminderAlarm {
    Adb root | Out-Null
    try {
        $null = Wait-For 'adb to run as root (needs a google_apis image)' { "$(Adb shell id -u 2>$null)".Trim() -eq '0' }
        # The alarm names its reminder; the newest one is this run's.
        $id = "$(Adb shell "sqlite3 /data/data/$pkg/databases/prana.db 'SELECT max(id) FROM reminderEntity'")".Trim()
        Adb shell am broadcast -n $receiver --el reminder_id $id | Out-Null
        $null = Wait-For 'the reminder notification' { Test-ReminderShown }
    } finally {
        Adb unroot | Out-Null
        $null = Wait-For 'adb to come back' { "$(Adb shell id -u 2>$null)".Trim() -eq '2000' }
    }
}

# --- Counting aids ------------------------------------------------------------
# Whether the app's window is the one keeping the screen on.
function Test-ScreenKeptOn {
    (Adb shell dumpsys window | Out-String) -match "mHoldScreenWindow=Window\{[^}\n]* $([regex]::Escape($pkg))/"
}

# --- Backup file --------------------------------------------------------------
function Get-BackupFiles { @(Adb shell 'ls /sdcard/Download/prana-backup-*.json 2>/dev/null' | Where-Object { $_ }) }

# Saves in the system's file picker, which must be showing Downloads. The file
# is the one that wasn't there before, so other backups are never touched.
function Save-BackupFile {
    $before = Get-BackupFiles
    Invoke-Tap (Wait-Node 'Back up to a file')
    $null = Wait-Node 'Downloads'
    $save = Wait-For "the file picker's Save button" {
        Get-Nodes | Where-Object { $_.Id -ceq 'android:id/button1' } | Select-Object -First 1
    }
    Invoke-Tap $save
    $script:backupFile = Wait-For 'the backup file in Downloads' {
        Get-BackupFiles | Where-Object { $_ -cnotin $before } | Select-Object -First 1
    }
}

function Open-BackupFile {
    if (-not $script:backupFile) { throw 'no backup file from this run' }
    Invoke-Tap (Wait-Node 'Restore from a file')
    Invoke-Tap (Wait-Node ($script:backupFile -replace '^.*/', ''))
}

function Open-DamagedBackupFile {
    if (-not $script:backupFile) { throw 'no backup file from this run' }
    Adb shell "echo damaged > '$($script:backupFile)'"
    Open-BackupFile
}

# --- Actions -----------------------------------------------------------------
function Invoke-Action($step) {
    switch ($step.Do) {
        'tap'  { Invoke-Tap (Wait-Node $step.Arg) }
        'back' { Adb shell input keyevent 4 }
        'key'  { Adb shell input keyevent $step.Arg }
        'type' {
            # Arg = @(field label, text): focus the field, clear it, type.
            # Keys sent before the keyboard is fully open can be lost (the
            # field then keeps part of its old text), so wait for it, and try
            # again if the field doesn't hold exactly the typed text.
            $field, $text = $step.Arg
            for ($try = 1; $try -le 3; $try++) {
                Invoke-Tap (Wait-Node $field)
                $null = Get-KeyboardTop
                Adb shell input keyevent 123 @(,67 * 40)
                Adb shell input text ($text -replace ' ', '%s')
                Start-Sleep -Milliseconds 300
                if (Test-Expect @(Get-Nodes) "=$text") { break }
            }
            Hide-KeyboardIfCovering $field
        }
        'menuFor' {
            # Arg = @(row text, menu content description): the row's ⋮ button.
            $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
            do {
                $nodes = @(Get-Nodes)
                $row = Find-Node $nodes $step.Arg[0]
                $btn = if ($row) {
                    $nodes | Where-Object { $_.Desc -ceq $step.Arg[1] -and $_.Y1 -le $row.Y2 -and $_.Y2 -ge $row.Y1 } | Select-Object -First 1
                }
                if ($btn) { Invoke-Tap $btn; return }
                Start-Sleep -Milliseconds 400
            } while ((Get-Date) -lt $deadline)
            throw "no '$($step.Arg[1])' button next to '$($step.Arg[0])'"
        }
        'switch' {
            # Arg = @(label, on): the switch beside the label, tapped only if it isn't already so.
            $label, $on = $step.Arg
            $row = Wait-Node $label
            $switch = Get-Nodes | Where-Object { $_.Checkable -and $_.Y1 -le $row.Y2 -and $_.Y2 -ge $row.Y1 } | Select-Object -First 1
            if (-not $switch) { throw "no switch next to '$label'" }
            if ($switch.Checked -ne $on) { Invoke-Tap $switch }
        }
        'run' { & $step.Arg }
        'none' { }
        default { throw "unknown action '$($step.Do)'" }
    }
}

# --- Steps -------------------------------------------------------------------
$count = 'Smoke Count'
$group = 'Smoke Group'
$eyes = 'Counting with eyes closed.'
$lq = [char]0x201C; $rq = [char]0x201D   # the snackbar's curly quotes
$steps = @(
    @{ Name = 'Home screen'; Do = 'none'; Expect = '=Prana', '=Japa', '=Gita widget', '=More' }
    @{ Name = 'Gita widget page'; Do = 'tap'; Arg = 'Gita widget'; Expect = '=On your widget now', 'Next verse', '=Theme' }
    @{ Name = 'Add the widget'; Do = 'run'; Arg = { Add-Widget } }
    @{ Name = 'Widget on the home screen'; Do = 'run'; Arg = { Show-Widget }; Expect = 'Bhagavad Gita', '=Show another verse' }
    @{ Name = 'Widget shows another verse'; Do = 'run'; Arg = { Test-WidgetRefresh } }
    @{ Name = 'Tap the widget opens the app'; Do = 'run'; Arg = { Invoke-WidgetTap 'gita_reference' }; Expect = '=On your widget now' }
    @{ Name = 'Back to home'; Do = 'back'; Expect = '=Japa', '=Gita widget' }
    @{ Name = 'Open Japa'; Do = 'tap'; Arg = 'Japa'; Expect = '=Add', '=Settings' }
    @{ Name = 'List screen'; Do = 'none'; Expect = '=Japa', '=Add', '=Settings', '=More' }
    @{ Name = 'Add menu'; Do = 'tap'; Arg = 'Add'; Expect = '=New count', '=New group' }
    @{ Name = 'New count opens counter'; Do = 'tap'; Arg = 'New count'; Expect = '=0', 'japa done', '=Undo one', '=Add one' }
    @{ Name = 'Add one counts 1'; Do = 'tap'; Arg = 'Add one'; Expect = '=1', 'japa done' }
    @{ Name = 'Counter settings dialog'; Do = 'tap'; Arg = 'Settings'; Expect = 'Goal (empty = none)', '=View', 'Default (Big Plus)', '=Click sound', '=Haptics', '=Cancel' }
    @{ Name = 'Counter settings cancel'; Do = 'tap'; Arg = 'Cancel'; Expect = '=Add one'; Absent = 'Goal (empty = none)' }
    @{ Name = 'Back to list'; Do = 'back'; Expect = '=Japa', '=Add' }
    @{ Name = 'Row menu'; Do = 'menuFor'; Arg = '^1 · Started', 'More options'; Expect = '=Rename', 'Groups…', '=Settings', '=Reset to 0', '=Delete' }
    @{ Name = 'Rename dialog'; Do = 'tap'; Arg = 'Rename'; Expect = '=Title', '=Save', '=Cancel' }
    @{ Name = 'Type new title'; Do = 'type'; Arg = 'Title', $count; Expect = "=$count" }
    @{ Name = 'Save title'; Do = 'tap'; Arg = 'Save'; Expect = "=$count", '=Japa' }
    @{ Name = 'Open the count'; Do = 'tap'; Arg = $count; Expect = '=Add one', '=0 malas · 1 / 108' }
    @{ Name = 'Tap the number to set it'; Do = 'tap'; Arg = '^1 done'; Expect = '=Set count', '=Japa done' }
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
    @{ Name = 'Sort menu'; Do = 'tap'; Arg = '⇅ Sort'; Expect = '=Japa count', 'Started date', '=Title' }
    @{ Name = 'Close sort menu'; Do = 'back'; Expect = '=Japa'; Absent = '=Japa count' }
    @{ Name = 'Global settings'; Do = 'tap'; Arg = 'Settings'; Expect = "=Defaults for every count that doesn't set its own.", '=Theme', '=Phone setting', '=Light', '=Night'; Absent = "doesn\'t" }
    @{ Name = 'Back from settings'; Do = 'back'; Expect = '=Japa', '=Add' }
    @{ Name = 'Settings for counting'; Do = 'tap'; Arg = 'Settings'; Expect = '=Keep screen on while counting', '=Count with volume keys' }
    @{ Name = 'Keep screen on'; Do = 'switch'; Arg = 'Keep screen on while counting', $true }
    @{ Name = 'Volume keys on'; Do = 'switch'; Arg = 'Count with volume keys', $true }
    @{ Name = 'Save settings'; Do = 'tap'; Arg = 'Save'; Expect = "=$count"; Absent = '=Count with volume keys' }
    @{ Name = 'Open the count'; Do = 'tap'; Arg = $count; Expect = '=Add one', '=108' }
    @{ Name = 'Screen is kept on'; Do = 'run'; Arg = { $null = Wait-For 'the app to keep the screen on' { Test-ScreenKeptOn } } }
    @{ Name = 'Volume up adds one'; Do = 'key'; Arg = 24; Expect = '=109', '=1 mala · 1 / 108' }
    @{ Name = 'Volume down undoes one'; Do = 'key'; Arg = 25; Expect = '=108', '=1 mala · 0 / 108' }
    @{ Name = 'Count with eyes closed'; Do = 'tap'; Arg = 'Count with eyes closed'; Expect = "$eyes 108 done."; Absent = '=Add one' }
    @{ Name = 'Tap near a corner adds one'; Do = 'run'; Arg = { Adb shell input tap 200 500 }; Expect = "$eyes 109 done." }
    @{ Name = 'Volume up adds one there too'; Do = 'key'; Arg = 24; Expect = "$eyes 110 done." }
    @{ Name = 'Screen is still kept on'; Do = 'run'; Arg = { $null = Wait-For 'the app to keep the screen on' { Test-ScreenKeptOn } } }
    @{ Name = 'Swipe left undoes one'; Do = 'run'; Arg = { Adb shell input swipe 800 1200 300 1200 200 }; Expect = "$eyes 109 done." }
    @{ Name = 'Press and hold leaves'; Do = 'run'; Arg = { Adb shell input swipe 500 1200 500 1200 1500 }; Expect = '=109', '=Add one'; Absent = $eyes }
    @{ Name = 'Eyes closed again'; Do = 'tap'; Arg = 'Count with eyes closed'; Expect = "$eyes 109 done." }
    @{ Name = 'Swipe left again'; Do = 'run'; Arg = { Adb shell input swipe 800 1200 300 1200 200 }; Expect = "$eyes 108 done." }
    @{ Name = 'Back leaves only that mode'; Do = 'back'; Expect = '=108', '=Add one'; Absent = $eyes }
    @{ Name = 'Back to list'; Do = 'back'; Expect = "=$count", '=Japa' }
    @{ Name = 'Screen may turn off again'; Do = 'run'; Arg = { $null = Wait-For 'the app to let the screen turn off' { -not (Test-ScreenKeptOn) } } }
    @{ Name = 'Settings again'; Do = 'tap'; Arg = 'Settings'; Expect = '=Count with volume keys' }
    @{ Name = 'Volume keys off'; Do = 'switch'; Arg = 'Count with volume keys', $false }
    @{ Name = 'Save settings'; Do = 'tap'; Arg = 'Save'; Expect = "=$count"; Absent = '=Count with volume keys' }
    @{ Name = 'More screen'; Do = 'tap'; Arg = 'More'; Expect = '=Send feedback', '=Check for updates', '=Share Prana', '=Reminders', '=Privacy policy', '=About', '=Open-source licences' }
    @{ Name = 'Reminders, none yet'; Do = 'tap'; Arg = 'Reminders'; Expect = '=Add a reminder', 'a little late'; Absent = '=Remove' }
    @{ Name = 'Add a reminder'; Do = 'tap'; Arg = 'Add a reminder'; Expect = '=Reminder time', '=OK' }
    @{ Name = 'The first one asks permission'; Do = 'tap'; Arg = 'OK'; Expect = '=Allow' }
    @{ Name = 'Allow notifications'; Do = 'tap'; Arg = 'Allow'; Expect = '=Repeat during the day', '=Remove'; Absent = 'allowed to show notifications' }
    @{ Name = 'Repeat it'; Do = 'switch'; Arg = 'Repeat during the day', $true; Expect = '=Every', '=Until', 'Times a day: 16, only from' }
    @{ Name = 'Repeat it no more'; Do = 'switch'; Arg = 'Repeat during the day', $false; Absent = '=Until' }
    @{ Name = 'Reminder alarm is set'; Do = 'run'; Arg = { $null = Wait-For 'the reminder alarm' { Test-ReminderAlarm } } }
    @{ Name = 'Alarm shows the notification'; Do = 'run'; Arg = { Invoke-ReminderAlarm } }
    @{ Name = 'Notification text'; Do = 'run'; Arg = { Adb shell cmd statusbar expand-notifications }; Expect = '=Time for japa', '=A quiet moment for your practice today.' }
    @{ Name = 'Tap it opens the app'; Do = 'tap'; Arg = 'Time for japa'; Expect = '=Add a reminder' }
    @{ Name = 'Notification is gone'; Do = 'run'; Arg = { $null = Wait-For 'the notification to go' { -not (Test-ReminderShown) } } }
    @{ Name = 'Remove the reminder'; Do = 'tap'; Arg = 'Remove'; Expect = '=Add a reminder'; Absent = '=Remove' }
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
    @{ Name = 'Show completed counts'; Do = 'tap'; Arg = '^▸ Completed'; Expect = "=$count", '✓ Completed' }
    @{ Name = 'Finished count is locked'; Do = 'tap'; Arg = $count; Expect = 'this count is locked' }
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
    @{ Name = 'Clean up: row menu'; Do = 'menuFor'; Arg = $count, 'More options'; Expect = '=Delete' }
    @{ Name = 'Clean up: delete dialog'; Do = 'tap'; Arg = 'Delete'; Expect = '=Cancel' }
    @{ Name = 'Clean up: confirm delete'; Do = 'tap'; Arg = 'Delete'; Expect = "Deleted $lq$count$rq" }
)

# --- Run ---------------------------------------------------------------------
$failed = 0
$i = 0
$script:backupFile = $null
foreach ($step in $steps) {
    $i++
    if ($failed) { Write-Host ("SKIP {0,2}. {1}" -f $i, $step.Name) -ForegroundColor Yellow; continue }
    $label = '{0,2}. {1}' -f $i, $step.Name
    $missing = @(); $present = @(); $err = $null
    try {
        Invoke-Action $step
        $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
        do {
            Start-Sleep -Milliseconds 400
            $nodes = @(Get-Nodes)
            $missing = @($step.Expect | Where-Object { $_ -and -not (Test-Expect $nodes $_) })
            $present = @($step.Absent | Where-Object { $_ -and (Test-Expect $nodes $_) })
        } while (($missing.Count -or $present.Count) -and (Get-Date) -lt $deadline)
    } catch { $err = $_.Exception.Message }

    if (-not $err -and -not $missing.Count -and -not $present.Count) {
        Write-Host "PASS $label" -ForegroundColor Green
        continue
    }
    $failed++
    Write-Host "FAIL $label" -ForegroundColor Red
    if ($err) { Write-Host "     error: $err" }
    if ($missing.Count) { Write-Host "     missing: $($missing -join ' | ')" }
    if ($present.Count) { Write-Host "     should be gone: $($present -join ' | ')" }
    New-Item -ItemType Directory -Force $outDir | Out-Null
    $shot = Join-Path $outDir ('{0:yyyyMMdd-HHmmss}-step{1:00}.png' -f (Get-Date), $i)
    Adb shell screencap -p /sdcard/prana-smoke.png
    Adb pull /sdcard/prana-smoke.png $shot *> $null
    Write-Host "     screenshot: $shot"
    $seen = @(Get-Nodes | ForEach-Object { if ($_.Text) { $_.Text } elseif ($_.Desc) { "[$($_.Desc)]" } })
    Write-Host "     on screen: $($seen -join ' | ')"
}

# Also after a failed step; only ever the file this run made.
if ($script:backupFile) { Adb shell "rm -f '$($script:backupFile)'" }

$crash = (Adb logcat -b crash -d | Out-String).Trim()
if ($crash) {
    $failed++
    Write-Host 'FAIL crash log is not empty:' -ForegroundColor Red
    Write-Host $crash
} else {
    Write-Host 'PASS crash log empty' -ForegroundColor Green
}

if ($failed) {
    Write-Host "$failed check(s) failed." -ForegroundColor Red
    Write-Host 'The run stopped early: delete any test data it left (a new count, "Smoke Count" or "Smoke Group") by hand,'
    Write-Host 'remove its reminder, and turn "Count with volume keys" off if it is still on.'
    exit 1
}
Write-Host "All $($steps.Count) steps passed." -ForegroundColor Green
exit 0
