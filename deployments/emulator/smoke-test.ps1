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
  crash log must be empty. The test creates counts ('Smoke Count', 'Smoke Two')
  and a group ('Smoke Group') and deletes them, so the emulator keeps its data.

  The steps come in parts that don't need each other. Each starts on Home and
  removes what it made, so -Part can run only the ones a change touches.

  It also puts the Gita widget on the home screen (and leaves it there), and
  adds a reminder, fires its alarm and removes it again. Only the
  system may fire the alarm, so that step runs adb as root, which needs a
  'google_apis' image, not a Play Store one.

  It backs up to a file in Downloads, restores it, tries it again damaged, and
  deletes it. The restore replaces the app's data with the backup taken moments
  before, so the emulator's own counts come back. It leaves 'Keep screen on
  while counting' on and 'Count with volume keys' off, their defaults, and also
  puts 'Click sound' on, the theme on 'Phone setting' and the lotus pond on
  the recorded japa, without an edited total.

  The debug app must have no reminders and no sankalpas of its own.

.PARAMETER Part
  The parts to run; all of them if left out.

.EXAMPLE
  .\deployments\emulator\smoke-test.ps1              # build, install, test
  .\deployments\emulator\smoke-test.ps1 -SkipBuild   # reuse the last debug APK
  .\deployments\emulator\smoke-test.ps1 -Part Breathe, Lotus
#>
param(
    [switch]$SkipBuild,
    [string]$Avd = 'prana_pixel',
    [ValidateSet('Core', 'Settings', 'Breathe', 'Sankalpa', 'Lotus', 'Reminders')]
    [string[]]$Part = @('Core', 'Settings', 'Breathe', 'Sankalpa', 'Lotus', 'Reminders'),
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

# Every command may change the screen, so what was read before it no longer counts (see Get-Screen).
$script:screen = $null
$script:raw = $null
function Adb {
    $script:screen = $null
    $script:raw = $null
    & $adbExe -s $serial @args
}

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
# The launcher's own intent, so an open app comes back on the page it was on.
function Open-App {
    Adb shell am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$pkg/com.shivavashi.prana.MainActivity" *> $null
}
Open-App

# --- Screen reading -----------------------------------------------------------
# `uiautomator dump` takes about 2 seconds, nearly all of it to start and to wait. ScreenReader.java reads
# the same way but stays running, which takes about 0.1 seconds. It is built here, with the JDK and the SDK.
function Build-ScreenReader {
    $source = Join-Path $PSScriptRoot 'ScreenReader.java'
    $build = Join-Path $outDir 'reader'
    $dex = Join-Path $build 'classes.dex'
    if ((Test-Path $dex) -and (Get-Item $dex).LastWriteTime -gt (Get-Item $source).LastWriteTime) { return $dex }
    $javac = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\javac.exe' } else { 'javac' }
    $newest = { [version]($_.Name -replace '^android-', '' -replace '^(\d+)$', '$1.0') }
    $platform = Get-ChildItem (Join-Path $sdk 'platforms') -Directory |
        Where-Object { $_.Name -match '^android-\d+(\.\d+)?$' } | Sort-Object $newest | Select-Object -Last 1
    $tools = Get-ChildItem (Join-Path $sdk 'build-tools') -Directory |
        Where-Object { $_.Name -match '^\d+(\.\d+)+$' } | Sort-Object { [version]$_.Name } | Select-Object -Last 1
    $android = Join-Path $platform.FullName 'android.jar'
    New-Item -ItemType Directory -Force $build | Out-Null
    & $javac --release 11 -nowarn -encoding UTF-8 -cp $android -d $build $source | Out-Host
    if ($LASTEXITCODE -ne 0) { throw 'ScreenReader.java did not compile.' }
    & (Join-Path $tools.FullName 'd8.bat') --min-api 31 --lib $android --output $build (Join-Path $build 'ScreenReader.class') | Out-Host
    if ($LASTEXITCODE -ne 0) { throw 'd8 failed on ScreenReader.' }
    $dex
}

$readerDex = Build-ScreenReader
$readerPath = '/data/local/tmp/prana-reader.dex'
Adb push $readerDex $readerPath *> $null
$screenSize = [regex]::Match((Adb shell wm size | Out-String), '\d+x\d+').Value
$script:reader = $null

function Read-ReaderLine {
    $line = $script:reader.StandardOutput.ReadLineAsync()
    if (-not $line.Wait(10000)) { throw 'the screen reader does not answer' }
    $line.Result
}

function Start-Reader {
    $info = [Diagnostics.ProcessStartInfo]::new($adbExe)
    $command = "CLASSPATH=/system/framework/uiautomator.jar:$readerPath exec app_process /system/bin ScreenReader"
    foreach ($a in '-s', $serial, 'shell', $command) { $info.ArgumentList.Add($a) }
    $info.RedirectStandardInput = $true
    $info.RedirectStandardOutput = $true
    $info.UseShellExecute = $false
    $info.StandardOutputEncoding = [Text.Encoding]::UTF8
    $script:reader = [Diagnostics.Process]::Start($info)
    if ((Read-ReaderLine) -ne 'READY') { throw 'the screen reader did not start' }
}

function Stop-Reader {
    if ($script:reader -and -not $script:reader.HasExited) {
        $script:reader.StandardInput.Close()   # it ends when there is nothing more to read
        if (-not $script:reader.WaitForExit(3000)) { $script:reader.Kill() }
    }
    $script:reader = $null
}

# Sends the reader one line and returns the line it answers.
function Invoke-Reader([string]$request) {
    # Twice, because the reader ends when adb restarts as root or back.
    for ($try = 1; $try -le 2; $try++) {
        try {
            if (-not $script:reader -or $script:reader.HasExited) { Start-Reader }
            $script:reader.StandardInput.WriteLine($request)
            $line = Read-ReaderLine
            if ($null -ne $line) { return $line }
        } catch { if ($try -eq 2) { throw } }
        Stop-Reader
    }
    ''
}

function Get-Nodes {
    $raw = Invoke-Reader $screenSize
    $script:raw = $raw
    $start = $raw.IndexOf('<?xml')
    if ($start -lt 0) { return @() }
    try { [xml]$doc = $raw.Substring($start) } catch { return @() }
    foreach ($n in $doc.SelectNodes('//node')) {
        if ($n.bounds -match '\[(\d+),(\d+)\]\[(\d+),(\d+)\]') {
            [pscustomobject]@{
                Text = $n.text; Desc = $n.'content-desc'; Id = $n.'resource-id'
                Checkable = $n.checkable -eq 'true'; Checked = $n.checked -eq 'true'
                Enabled = $n.enabled -eq 'true'; Clickable = $n.clickable -eq 'true'
                X1 = [int]$Matches[1]; Y1 = [int]$Matches[2]; X2 = [int]$Matches[3]; Y2 = [int]$Matches[4]
            }
        }
    }
}

# The screen once it stands still: read until two reads in a row are the same, so that a tap can't land
# where a menu or page was only on its way. The read that let the last step pass counts as the first.
# A screen that never stands still, such as a running Breathe session, is taken as it is after a few reads.
function Get-Screen {
    if (-not $script:screen) {
        for ($i = 1; $i -le 5; $i++) {
            $before = $script:raw
            if ($before) { Start-Sleep -Milliseconds 80 }
            $nodes = @(Get-Nodes)
            if ($before -and $script:raw -ceq $before) { break }
        }
        $script:screen = $nodes
    }
    $script:screen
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

# Whether the button with this text, or the row or chip around it, has $test.
function Test-Around($nodes, [string]$label, [scriptblock]$test) {
    $n = Find-Node $nodes $label
    if (-not $n) { return $false }
    [bool]($nodes | Where-Object { $_.X1 -le $n.X1 -and $_.Y1 -le $n.Y1 -and $_.X2 -ge $n.X2 -and $_.Y2 -ge $n.Y2 } |
        Where-Object $test)
}

# The switch beside the label, or the chip, radio row or segment around it.
function Find-Checkable($nodes, [string]$label) {
    $n = Find-Node $nodes $label
    if (-not $n) { return $null }
    $row = @($nodes | Where-Object { $_.Checkable -and $_.Y1 -le $n.Y2 -and $_.Y2 -ge $n.Y1 })
    $around = $row | Where-Object { $_.X1 -le $n.X1 -and $_.X2 -ge $n.X2 } | Select-Object -First 1
    if ($around) { $around } else { $row | Select-Object -First 1 }
}

# What a step expects of the screen and doesn't find there, in words.
function Get-Unmet($step, $nodes) {
    $step.Expect | Where-Object { $_ -and -not (Test-Expect $nodes $_) }
    foreach ($label in $step.Checked | Where-Object { $_ }) {
        $c = Find-Checkable $nodes $label
        if (-not ($c -and $c.Checked)) { "$label (on)" }
    }
    foreach ($label in $step.Unchecked | Where-Object { $_ }) {
        $c = Find-Checkable $nodes $label
        if (-not $c -or $c.Checked) { "$label (off)" }
    }
    foreach ($label in $step.Enabled | Where-Object { $_ }) {
        if (-not (Test-Around $nodes $label { $_.Clickable -and $_.Enabled })) { "$label (can be tapped)" }
    }
    foreach ($label in $step.Disabled | Where-Object { $_ }) {
        if (-not (Test-Around $nodes $label { -not $_.Enabled })) { "$label (can't be tapped)" }
    }
}

function Wait-Node([string]$label) {
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    do {
        $isFresh = -not $script:screen
        $node = Find-Node @(Get-Screen) $label
        if ($node) { return $node }
        $script:screen = $null
        if ($isFresh) { Start-Sleep -Milliseconds 200 }
    } while ((Get-Date) -lt $deadline)
    throw "nothing on screen labelled '$label'"
}

function Invoke-Tap($node) {
    $script:screen = $null
    $script:raw = $null
    $at = "$([int](($node.X1 + $node.X2) / 2)) $([int](($node.Y1 + $node.Y2) / 2))"
    if ((Invoke-Reader "tap $at") -ne 'true') { throw "could not tap at $at" }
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
    Close-Keyboard
    if (-not (Find-Node (Get-Nodes) $field)) { throw "Back closed the dialog along with the keyboard ('$field' is gone)" }
}

# On a page the keyboard hides the fields and buttons below, and takes the next Back for itself. It waits
# for the keyboard to be gone: a second Back while it is still closing would leave the page.
function Close-Keyboard {
    if ((Adb shell dumpsys window | Out-String) -notmatch 'mImeShowing=true') { return }
    Adb shell input keyevent 4
    $null = Wait-For 'the keyboard to close' { (Adb shell dumpsys window | Out-String) -notmatch 'mImeShowing=true' }
}

# Runs $test until it returns something, and returns that.
function Wait-For([string]$what, [scriptblock]$test, [int]$Seconds = $TimeoutSeconds) {
    $deadline = (Get-Date).AddSeconds($Seconds)
    do {
        $result = & $test
        if ($result) { return $result }
        Start-Sleep -Milliseconds 200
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
    Invoke-Tap (Wait-Node "$($before.DayOfWeek)")
    $null = Wait-For "the alarm to skip $($before.DayOfWeek)" { (Get-ReminderAlarmTime) -eq $before.AddDays(1) }
}

# Going back restarts adb, so it is done once, at the end of the run.
function Exit-Root {
    if (-not $script:isRoot) { return }
    Adb unroot | Out-Null
    $null = Wait-For 'adb to come back' { "$(Adb shell id -u 2>$null)".Trim() -eq '2000' }
}

# Animations only make every step wait. Breathe turns them on again, because its circle follows them.
$animationScales = 'window_animation_scale', 'transition_animation_scale', 'animator_duration_scale'
$scalesBefore = @{}
foreach ($a in $animationScales) { $scalesBefore[$a] = "$(Adb shell settings get global $a)".Trim() }
function Set-Animations([bool]$on) { foreach ($a in $animationScales) { Adb shell settings put global $a ([int]$on) } }
function Restore-Animations {
    foreach ($a in $animationScales) {
        if ($scalesBefore[$a] -eq 'null') { Adb shell settings delete global $a | Out-Null }
        else { Adb shell settings put global $a $scalesBefore[$a] }
    }
}

# Fires the alarm's broadcast now, instead of waiting until the reminder's time.
# With -LeftOut it must show nothing; `am broadcast` returns when the app is done with it.
function Invoke-ReminderAlarm([switch]$LeftOut) {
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
    $script:madeFiles += $script:backupFile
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

# --- Test data ----------------------------------------------------------------
# From here on, several taps make one step; each waits for its label.
function Invoke-Taps([string[]]$labels) { foreach ($l in $labels) { Invoke-Tap (Wait-Node $l) } }

# The same, where '<' is Back.
function Invoke-Path([string[]]$path) {
    foreach ($l in $path) {
        if ($l -eq '<') { Adb shell input keyevent 4; Start-Sleep -Milliseconds 400 } else { Invoke-Taps $l }
    }
}

# Taps a button that asks first, checks the question, and taps the dialog's button of the same name.
function Confirm-Tap([string]$label, [string]$question) {
    Invoke-Taps $label
    $null = Wait-Node $question
    $null = Wait-Node 'Cancel'
    Invoke-Tap (Get-Screen | Where-Object { $_.Text -ceq $label } | Select-Object -Last 1)
}

# Goes to the home screen. The app hears of it only when Android stops it, up to a second later.
function Exit-App {
    Adb shell input keyevent 3
    $null = Wait-For 'the app to stop' {
        (Adb shell dumpsys activity activities | Out-String) -match "(?s)Hist +#\d+: ActivityRecord\{[^\n]* $([regex]::Escape($pkg))/((?!Hist +#).)*?\bstate=STOPPED"
    }
}

function Restart-App {
    Adb shell am force-stop $pkg
    Open-App
    # Usually 2 seconds, but the emulator's graphics can stall for half a minute while an app starts.
    $null = Wait-For 'Home' { Find-Node @(Get-Nodes) 'Your counts and groups' } -Seconds 60
}

# From the Japa list and back to it.
function New-Count([string]$title) {
    Invoke-Taps 'Add', 'New count'
    # A new count is named after the time, so its row can't be mistaken for another.
    $new = Wait-For 'the new count' {
        Get-Nodes | Where-Object { $_.Text -match '^\d{4}-\d\d-\d\dT\d\d:\d\d' } | Select-Object -First 1
    }
    $null = Wait-Node 'Add one'
    Invoke-Action @{ Do = 'back' }
    $null = Wait-Node 'Add'
    Invoke-Action @{ Do = 'menuFor'; Arg = $new.Text, 'More options' }
    Invoke-Taps 'Rename'
    Invoke-Action @{ Do = 'type'; Arg = 'Title', $title }
    Invoke-Taps 'Save'
}

# From the Japa list and back to it.
function New-Group([string]$name, [string[]]$titles) {
    Invoke-Taps 'Add', 'New group'
    Invoke-Action @{ Do = 'type'; Arg = 'Name', $name }
    Invoke-Action @{ Do = 'type'; Arg = 'Target count', '1000' }
    Invoke-Taps $titles
    Invoke-Taps 'Save'
}

# From a page that lists the count, and back to it.
function Set-Japa([string]$title, [int]$japa) {
    Invoke-Taps $title, '^0 done'
    Invoke-Action @{ Do = 'type'; Arg = 'Japa done', "$japa" }
    Invoke-Taps 'Save'
    $null = Wait-Node "^$japa done"
    Invoke-Action @{ Do = 'back' }
}

function Remove-Count([string]$title) {
    Invoke-Action @{ Do = 'menuFor'; Arg = $title, 'More options' }
    Invoke-Taps 'Delete'
    $null = Wait-Node 'Cancel'
    Invoke-Taps 'Delete'
}

# --- Breathe and Lotus --------------------------------------------------------
function Get-TimeLeft { (Get-Nodes | Where-Object { $_.Text -match '^\d+:\d\d left$' } | Select-Object -First 1).Text }

function Test-BreathStandsStill {
    $before = Wait-For 'the time left' { Get-TimeLeft }
    Start-Sleep -Seconds 2
    $after = Wait-For 'the time left' { Get-TimeLeft }
    if ($after -cne $before) { throw "the time went on while paused: $before, then $after" }
}

function Get-PondJapa {
    $node = Wait-For "the pond's total" {
        Get-Nodes | Where-Object { $_.Text -match '^[\d,]+ japa$' } | Select-Object -First 1
    }
    [long]($node.Text -replace '\D')
}

# The emulator's own japa grows the pond too, so compare with what there was before.
function Test-PondJapa([long]$expected) {
    $null = Wait-For "$expected japa in the pond" { (Get-PondJapa) -eq $expected }
}

# From the summary and back to it.
function Set-PondJapa([long]$total) {
    Invoke-Taps 'Edit total'
    Invoke-Action @{ Do = 'type'; Arg = 'Japa in the pond', "$total" }
    Invoke-Taps 'Save'
    Test-PondJapa $total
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
                $null = Wait-For "'$field' to be emptied" { (Invoke-Reader 'clear') -eq 'true' }
                Adb shell input text ($text -replace ' ', '%s')
                Start-Sleep -Milliseconds 300
                if (Test-Expect @(Get-Nodes) "=$text") { break }
            }
            Hide-KeyboardIfCovering $field
        }
        'fill' {
            # 'type' for a field on a page instead of in a dialog.
            Invoke-Action @{ Do = 'type'; Arg = $step.Arg }
            Close-Keyboard
        }
        'menuFor' {
            # Arg = @(row text, menu content description): the row's ⋮ button.
            $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
            do {
                $nodes = @(Get-Screen)
                $row = Find-Node $nodes $step.Arg[0]
                $btn = if ($row) {
                    $nodes | Where-Object { $_.Desc -ceq $step.Arg[1] -and $_.Y1 -le $row.Y2 -and $_.Y2 -ge $row.Y1 } | Select-Object -First 1
                }
                if ($btn) { Invoke-Tap $btn; return }
                $script:screen = $null
                Start-Sleep -Milliseconds 200
            } while ((Get-Date) -lt $deadline)
            throw "no '$($step.Arg[1])' button next to '$($step.Arg[0])'"
        }
        'switch' {
            # Arg = @(label, on): the switch beside the label, tapped only if it isn't already so.
            $label, $on = $step.Arg
            $row = Wait-Node $label
            $switch = Get-Screen | Where-Object { $_.Checkable -and $_.Y1 -le $row.Y2 -and $_.Y2 -ge $row.Y1 } | Select-Object -First 1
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
$count2 = 'Smoke Two'
$group = 'Smoke Group'
$eyes = 'Counting with eyes closed.'
$lq = [char]0x201C; $rq = [char]0x201D   # the snackbar's curly quotes
$core = @(
    @{ Name = 'Home screen'; Do = 'none'; Expect = '=Prana', '=Japa', '=Sankalpa', '=Breathe', '=Lotus', '=Gita widget', '=More' }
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
    @{ Name = 'Allow notifications'; Do = 'run'; Arg = { Invoke-SystemTap 'Allow' }; Expect = '=Repeat during the day', '=Remove'; Absent = 'allowed to show notifications' }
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

$start = @{ Name = 'Start on Home'; Do = 'run'; Arg = { Restart-App }; Expect = '=Japa', '=Sankalpa', '=Breathe', '=Lotus', '=More' }
$allow = @{ Name = 'Allow notifications'; Do = 'run'; Arg = { Adb shell pm grant $pkg $notifications } }

$settingsPage = @(
    $start
    @{ Name = 'More screen'; Do = 'tap'; Arg = 'More'; Expect = '=Settings', '=Reminders' }
    @{ Name = 'Settings page'; Do = 'tap'; Arg = 'Settings'; Expect = '=View', '=Haptics', '=Theme', '=Reminders', '=Gita widget', '=Back up and restore'; Absent = '=Save' }
    @{ Name = 'Click sound off'; Do = 'switch'; Arg = 'Click sound', $false; Unchecked = 'Click sound' }
    @{ Name = 'Night theme'; Do = 'tap'; Arg = 'Night'; Checked = 'Night'; Unchecked = 'Phone setting' }
    @{ Name = 'Start the app again'; Do = 'run'; Arg = { Restart-App }; Expect = '=Japa' }
    @{ Name = 'Open Japa'; Do = 'tap'; Arg = 'Japa'; Expect = '=Add' }
    @{ Name = 'Its settings show the same'; Do = 'tap'; Arg = 'Settings'; Expect = '=Save'; Checked = 'Night'; Unchecked = 'Click sound', 'Phone setting' }
    @{ Name = 'Cancel'; Do = 'tap'; Arg = 'Cancel'; Expect = '=Add'; Absent = '=Theme' }
    @{ Name = 'More screen'; Do = 'tap'; Arg = 'More'; Expect = '=Settings' }
    @{ Name = 'Settings page again'; Do = 'tap'; Arg = 'Settings'; Checked = 'Night'; Unchecked = 'Click sound' }
    @{ Name = 'Click sound on'; Do = 'switch'; Arg = 'Click sound', $true; Checked = 'Click sound' }
    @{ Name = 'Theme of the phone'; Do = 'tap'; Arg = 'Phone setting'; Checked = 'Phone setting'; Unchecked = 'Night' }
    @{ Name = 'Link to Reminders'; Do = 'tap'; Arg = 'Reminders'; Expect = 'a little late' }
    @{ Name = 'Back to Settings'; Do = 'back'; Expect = '=Click sound' }
    @{ Name = 'Link to the Gita widget'; Do = 'tap'; Arg = 'Gita widget'; Expect = '=On your widget now' }
    @{ Name = 'Back to Settings'; Do = 'back'; Expect = '=Click sound' }
    @{ Name = 'Link to the backup'; Do = 'tap'; Arg = 'Back up and restore'; Expect = '=Back up to a file' }
    @{ Name = 'Back to Settings'; Do = 'back'; Expect = '=Click sound' }
)

$minutesError = 'Enter a number from 1 to 60.'
$boxError = 'Enter a number from 2 to 20.'
$breathe = @(
    $start
    @{ Name = 'Breathe'; Do = 'tap'; Arg = 'Breathe'; Expect = '=Box breath', '=Om chant', '=5 min', '=10 min', 'If you feel dizzy'; Checked = 'Even breath', '3 min'; Enabled = 'Start' }
    @{ Name = 'Own length'; Do = 'fill'; Arg = 'Minutes', '7'; Expect = '=7'; Unchecked = '3 min', '5 min', '10 min'; Enabled = 'Start'; Absent = $minutesError }
    @{ Name = 'No minutes'; Do = 'fill'; Arg = 'Minutes', '0'; Expect = "=$minutesError"; Disabled = 'Start' }
    @{ Name = 'Too many minutes'; Do = 'fill'; Arg = 'Minutes', '61'; Expect = "=$minutesError"; Disabled = 'Start' }
    @{ Name = '5 minutes'; Do = 'tap'; Arg = '5 min'; Expect = '=5'; Checked = '5 min'; Enabled = 'Start'; Absent = $minutesError }
    @{ Name = 'Animations on'; Do = 'run'; Arg = { Set-Animations $true } }
    @{ Name = 'Om chant'; Do = 'tap'; Arg = 'Om chant'; Checked = 'Om chant'; Unchecked = 'Even breath' }
    @{ Name = 'Chant Om'; Do = 'tap'; Arg = 'Start'; Expect = '=Chant Om' }
    @{ Name = 'Stop chanting'; Do = 'tap'; Arg = 'Stop'; Expect = '=Start' }
    @{ Name = 'Box breath'; Do = 'tap'; Arg = 'Box breath'; Expect = '=Seconds for each side', 'In for 4, hold for 4'; Checked = 'Box breath' }
    @{ Name = 'Too many seconds'; Do = 'fill'; Arg = 'Seconds for each side', '21'; Expect = "=$boxError"; Disabled = 'Start' }
    @{ Name = 'Own seconds'; Do = 'fill'; Arg = 'Seconds for each side', '6'; Expect = 'In for 6, hold for 6'; Enabled = 'Start'; Absent = $boxError }
    @{ Name = 'Box in'; Do = 'tap'; Arg = 'Start'; Expect = '=Breathe in', ' left' }
    @{ Name = 'Box hold'; Do = 'none'; Expect = '=Hold' }
    @{ Name = 'Stop the box'; Do = 'tap'; Arg = 'Stop'; Expect = '=Start' }
    @{ Name = 'Even breath again'; Do = 'tap'; Arg = 'Even breath'; Checked = 'Even breath' }
    @{ Name = 'One minute'; Do = 'fill'; Arg = 'Minutes', '1'; Expect = '=1'; Enabled = 'Start' }
    @{ Name = 'Start'; Do = 'tap'; Arg = 'Start'; Expect = '=Breathe in', ' left', '=Pause', '=Stop' }
    @{ Name = 'Then out'; Do = 'none'; Expect = '=Breathe out' }
    @{ Name = 'Screen is kept on'; Do = 'run'; Arg = { $null = Wait-For 'the app to keep the screen on' { Test-ScreenKeptOn } } }
    @{ Name = 'Pause'; Do = 'tap'; Arg = 'Pause'; Expect = '=Paused', '=Resume' }
    @{ Name = 'Time stands still'; Do = 'run'; Arg = { Test-BreathStandsStill }; Expect = '=Paused' }
    @{ Name = 'Resume'; Do = 'tap'; Arg = 'Resume'; Expect = '=Pause'; Absent = '=Paused' }
    @{ Name = 'Leave the app'; Do = 'run'; Arg = { Exit-App }; Absent = ' left' }
    @{ Name = 'Come back to a pause'; Do = 'run'; Arg = { Open-App }; Expect = '=Paused', '=Resume' }
    @{ Name = 'It ends by itself'; Do = 'tap'; Arg = 'Resume'; Expect = '=Session complete', '=Done'; Timeout = 90 }
    @{ Name = 'Done'; Do = 'tap'; Arg = 'Done'; Expect = '=Start' }
    @{ Name = 'Animations off'; Do = 'run'; Arg = { Set-Animations $false } }
)

$daysError = 'Enter a number from 1 to 365.'
$intention = 'For peace'
$sankalpa = @(
    $allow
    $start
    @{ Name = 'Two counts'; Do = 'run'; Arg = { Invoke-Taps 'Japa'; New-Count $count; New-Count $count2 }; Expect = "=$count", "=$count2" }
    @{ Name = 'A goal for the second'; Do = 'run'; Arg = {
            Invoke-Action @{ Do = 'menuFor'; Arg = $count2, 'More options' }
            Invoke-Taps 'Settings'
            Invoke-Action @{ Do = 'type'; Arg = 'Goal (empty = none)', '500' }
            Invoke-Taps 'Save'
        }; Expect = '0 / 500 · Started' }
    @{ Name = 'A group of both'; Do = 'run'; Arg = { New-Group $group $count, $count2 }; Expect = "=$group", '=0 / 1,000 japa' }
    @{ Name = 'No sankalpa yet'; Do = 'run'; Arg = { Invoke-Path '<', 'Sankalpa' }; Expect = 'A sankalpa is a vow', '=New sankalpa'; Absent = '=End early', '=Past' }

    # With a group
    @{ Name = 'New sankalpa'; Do = 'tap'; Arg = 'New sankalpa'; Expect = "=$count", "=$group", 'Or a group', '=108'; Checked = '21 days'; Disabled = 'Begin today' }
    @{ Name = 'Goal too close'; Do = 'tap'; Arg = $count2; Expect = 'This count locks at its goal, 500 japa from now'; Checked = $count2; Disabled = 'Begin today' }
    @{ Name = 'Choose the group'; Do = 'tap'; Arg = $group; Checked = $group; Unchecked = $count, $count2; Enabled = 'Begin today'; Absent = 'locks at its goal' }
    @{ Name = 'Own length'; Do = 'fill'; Arg = 'Days', '33'; Expect = '=33'; Unchecked = '21 days', '40 days', '108 days'; Enabled = 'Begin today' }
    @{ Name = 'No days'; Do = 'fill'; Arg = 'Days', '0'; Expect = "=$daysError"; Disabled = 'Begin today' }
    @{ Name = 'Too many days'; Do = 'fill'; Arg = 'Days', '366'; Expect = "=$daysError"; Disabled = 'Begin today' }
    @{ Name = '40 days'; Do = 'tap'; Arg = '40 days'; Expect = '=40'; Checked = '40 days'; Enabled = 'Begin today'; Absent = $daysError }
    @{ Name = 'Begin with the group'; Do = 'tap'; Arg = 'Begin today'; Expect = "=$group", 'A group: japa on any', '=Day 1 of 40', '=Today: 0 / 108', '=Kept: 0 · Missed: 0' }
    @{ Name = 'Count now opens the group'; Do = 'tap'; Arg = 'Count now'; Expect = 'Active (2)', "=$count", "=$count2" }
    @{ Name = 'Half on each count'; Do = 'run'; Arg = { Set-Japa $count 54; Set-Japa $count2 54 }; Expect = 'Active (2)' }
    @{ Name = 'They add up'; Do = 'back'; Expect = '=Today: 108 / 108, kept ✓', '=Kept: 1 · Missed: 0' }
    @{ Name = 'Delete group warns'; Do = 'run'; Arg = { Invoke-Path '<', 'Japa'; Invoke-Action @{ Do = 'menuFor'; Arg = $group, 'Group options' }; Invoke-Taps 'Delete' }; Expect = 'A sankalpa kept with this group ends.', '=Keep counts' }
    @{ Name = 'Delete the group'; Do = 'tap'; Arg = 'Keep counts'; Expect = "=$count", "=$count2"; Absent = "=$group" }
    @{ Name = 'Its sankalpa ended'; Do = 'run'; Arg = { Invoke-Path '<', 'Sankalpa' }; Expect = '=Past', "=$group", '=Ended', '=108 a day for 40 days', '=Kept: 1 · Missed: 0'; Absent = '=Count now' }
    @{ Name = 'Remove it'; Do = 'run'; Arg = { Confirm-Tap 'Remove' 'Remove this sankalpa?' }; Expect = 'A sankalpa is a vow'; Absent = '=Past', '=Ended', '=Cancel' }

    # With a count
    @{ Name = 'New sankalpa for a count'; Do = 'run'; Arg = { Invoke-Taps 'New sankalpa', $count }; Checked = $count; Enabled = 'Begin today'; Absent = 'Or a group' }
    @{ Name = 'Japa every day'; Do = 'fill'; Arg = 'Japa every day', '56'; Expect = '=56' }
    @{ Name = 'Intention'; Do = 'fill'; Arg = 'Intention', $intention; Expect = "=$intention"; Enabled = 'Begin today' }
    @{ Name = "Today's japa counts already"; Do = 'tap'; Arg = 'Begin today'; Expect = "=$count", "=$intention", '=Day 1 of 21', '=Today: 54 / 56', '=Kept: 0 · Missed: 0' }

    # Its reminder
    @{ Name = 'Reminders, none yet'; Do = 'run'; Arg = { Invoke-Path '<', 'More', 'Reminders' }; Expect = '=Add a reminder'; Absent = '=Remove' }
    @{ Name = 'Add one'; Do = 'run'; Arg = { Invoke-Taps 'Add a reminder', 'OK', 'For: Any japa' }; Expect = '=Remind me of', "=$count, 56 a day" }
    @{ Name = 'For the sankalpa'; Do = 'tap'; Arg = "$count, 56 a day"; Expect = "=For: $count, 56 a day"; Absent = '=Remind me of' }
    @{ Name = 'Its alarm shows it'; Do = 'run'; Arg = { Invoke-ReminderAlarm; Adb shell cmd statusbar expand-notifications }; Expect = '=Your sankalpa today' }
    @{ Name = 'Tap it opens the app'; Do = 'tap'; Arg = 'Your sankalpa today'; Expect = '=Add a reminder' }
    @{ Name = 'Notification is gone'; Do = 'run'; Arg = { $null = Wait-For 'the notification to go' { -not (Test-ReminderShown) } } }
    @{ Name = 'Count now opens the count'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Sankalpa', 'Count now' }; Expect = '=54', '=Add one' }
    @{ Name = 'Do the last two'; Do = 'run'; Arg = { Invoke-Taps 'Add one'; $null = Wait-Node '55'; Invoke-Taps 'Add one' }; Expect = '=56' }
    @{ Name = 'Today is kept'; Do = 'back'; Expect = '=Today: 56 / 56, kept ✓', '=Kept: 1 · Missed: 0' }
    @{ Name = 'No reminder on a kept day'; Do = 'run'; Arg = { Invoke-ReminderAlarm -LeftOut } }

    # Backup, ending it, and restoring
    @{ Name = 'Lotus before the backup'; Do = 'run'; Arg = { Invoke-Path '<', 'Lotus'; $script:pond = Get-PondJapa } }
    @{ Name = 'Back up'; Do = 'run'; Arg = { Invoke-Path '<', 'More', 'Back up and restore'; Save-BackupFile }; Expect = '=Backup saved.' }
    @{ Name = 'End early asks'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Sankalpa', 'End early' }; Expect = '=End this sankalpa?' }
    @{ Name = 'Cancel keeps it'; Do = 'tap'; Arg = 'Cancel'; Expect = '=Day 1 of 21'; Absent = '=End this sankalpa?', '=Past' }
    @{ Name = 'End early'; Do = 'run'; Arg = { Confirm-Tap 'End early' 'End this sankalpa?' }; Expect = '=Past', '=Ended', '=Kept: 1 · Missed: 0'; Absent = '=Count now' }
    @{ Name = 'Its reminder is over'; Do = 'run'; Arg = { Invoke-Path '<', 'More', 'Reminders' }; Expect = '=For: a sankalpa that has ended', 'come any more' }
    @{ Name = 'And shows nothing'; Do = 'run'; Arg = { Invoke-ReminderAlarm -LeftOut } }
    @{ Name = 'Remove the reminder'; Do = 'tap'; Arg = 'Remove'; Expect = '=Add a reminder'; Absent = '=Remove' }
    @{ Name = 'Pick the backup'; Do = 'run'; Arg = { Invoke-Path '<', 'Back up and restore'; Open-BackupFile }; Expect = '=Replace everything?' }
    @{ Name = 'Restore it'; Do = 'tap'; Arg = 'Replace'; Expect = '=Backup restored.' }
    @{ Name = 'The lotus is the same'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Lotus'; Test-PondJapa $script:pond } }
    @{ Name = 'The sankalpa is active again'; Do = 'run'; Arg = { Invoke-Path '<', 'Sankalpa' }; Expect = "=$intention", '=Day 1 of 21', '=Today: 56 / 56, kept ✓', '=Count now'; Absent = '=Past' }

    # Without its count
    @{ Name = 'Delete the other count'; Do = 'run'; Arg = { Invoke-Path '<', 'Japa'; Remove-Count $count2 }; Expect = "Deleted $lq$count2$rq" }
    @{ Name = 'Delete its count'; Do = 'run'; Arg = { Remove-Count $count }; Expect = "Deleted $lq$count$rq" }
    @{ Name = 'The sankalpa says so'; Do = 'run'; Arg = { Invoke-Path '<', 'Sankalpa' }; Expect = "=$count", 'This count was deleted', '=End early'; Absent = '=Count now' }
    @{ Name = 'End it'; Do = 'run'; Arg = { Confirm-Tap 'End early' 'End this sankalpa?' }; Expect = '=Ended'; Absent = '=End early' }
    @{ Name = 'Clean up: remove it'; Do = 'run'; Arg = { Confirm-Tap 'Remove' 'Remove this sankalpa?' }; Expect = 'A sankalpa is a vow'; Absent = '=Past' }
)

$lotus = @(
    $start
    @{ Name = 'A count'; Do = 'run'; Arg = { Invoke-Taps 'Japa'; New-Count $count }; Expect = "=$count" }
    @{ Name = 'Lotus pond'; Do = 'run'; Arg = { Invoke-Path '<', 'Lotus'; $script:pond = Get-PondJapa }; Expect = '=Lotus pond', 'A pond with four sections', 'Next flower: ', '=Tap a section to look closer.' }
    @{ Name = 'A section up close'; Do = 'tap'; Arg = '^Red section'; Expect = '=Red · Muladhara (root)', '=Grounding and stability', ' of 108 japa'; Absent = 'Next flower: ' }
    @{ Name = 'The whole pond again'; Do = 'tap'; Arg = 'Whole pond'; Expect = 'Next flower: ' }
    @{ Name = 'Zoom in and out'; Do = 'run'; Arg = { Invoke-Taps 'Zoom in', 'Zoom in', 'Zoom out' }; Expect = 'Next flower: ' }
    @{ Name = 'A whole mala'; Do = 'run'; Arg = { Invoke-Path '<', 'Japa'; Set-Japa $count 108 }; Expect = '108 · Started' }
    @{ Name = 'Grows the pond'; Do = 'run'; Arg = { $script:pond += 108; Invoke-Path '<', 'Lotus'; Test-PondJapa $script:pond } }

    # The summary and its editable total
    @{ Name = 'Summary'; Do = 'tap'; Arg = 'Summary'; Expect = '=Edit total', '=Violet · Sahasrara (crown)', '=Blue · Vishuddha (throat)', '=Yellow · Manipura (solar plexus)'; Absent = 'by you' }
    @{ Name = '99 red flowers'; Do = 'run'; Arg = { Set-PondJapa 10692 }; Expect = '=10,692 japa', 'by you' }
    @{ Name = 'In the pond'; Do = 'back'; Expect = '=Red section, flowers in bloom: 99', '=Yellow section, flowers in bloom: 0', '=Next flower: 108 japa to go' }
    @{ Name = 'The hundredth'; Do = 'run'; Arg = { Invoke-Taps 'Summary'; Set-PondJapa 10800 }; Expect = '=In bloom: 1 · 10,800 japa' }
    @{ Name = 'Clears the section'; Do = 'back'; Expect = '=Red cleared: its 100 flowers became a new one in Yellow.', '=Red section, flowers in bloom: 0', '=Yellow section, flowers in bloom: 1' }
    @{ Name = 'Told only once'; Do = 'run'; Arg = { Restart-App; Invoke-Taps 'Lotus' }; Expect = '=10,800 japa'; Absent = 'Red cleared' }
    @{ Name = 'From the summary to a section'; Do = 'run'; Arg = { Invoke-Taps 'Summary', 'Yellow · Manipura (solar plexus)' }; Expect = '=Lotus pond', '=Power and will', '=Growing: 0 of 10,800 japa' }
    @{ Name = 'Back to the recorded japa'; Do = 'run'; Arg = { Invoke-Taps 'Summary', 'Edit total', 'Use my recorded japa'; Test-PondJapa $script:pond }; Absent = 'by you' }
    @{ Name = 'Delete the count'; Do = 'run'; Arg = { Invoke-Path '<', '<', 'Japa'; Remove-Count $count }; Expect = "Deleted $lq$count$rq" }
    @{ Name = 'Its japa stays'; Do = 'run'; Arg = { Invoke-Path '<', 'Lotus'; Test-PondJapa $script:pond } }
)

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

$parts = [ordered]@{
    Core = $core; Settings = $settingsPage; Breathe = $breathe; Sankalpa = $sankalpa; Lotus = $lotus; Reminders = $reminders
}
# In the order above, whatever order they were asked for in.
$steps = @($parts.Keys | Where-Object { $_ -in $Part } | ForEach-Object { $parts[$_] })

# --- Run ---------------------------------------------------------------------
$failed = 0
$i = 0
$script:backupFile = $null
$script:madeFiles = @()
$script:isRoot = $false
Set-Animations $false
foreach ($step in $steps) {
    $i++
    if ($failed) { Write-Host ("SKIP {0,2}. {1}" -f $i, $step.Name) -ForegroundColor Yellow; continue }
    $label = '{0,2}. {1}' -f $i, $step.Name
    $missing = @(); $present = @(); $err = $null
    $began = Get-Date
    try {
        Invoke-Action $step
        $wait = if ($step.Timeout) { $step.Timeout } else { $TimeoutSeconds }
        $deadline = (Get-Date).AddSeconds($wait)
        do {
            Start-Sleep -Milliseconds 200
            $nodes = @(Get-Nodes)
            $missing = @(Get-Unmet $step $nodes)
            $present = @($step.Absent | Where-Object { $_ -and (Test-Expect $nodes $_) })
        } while (($missing.Count -or $present.Count) -and (Get-Date) -lt $deadline)
    } catch { $err = $_.Exception.Message }

    if (-not $err -and -not $missing.Count -and -not $present.Count) {
        Write-Host ('PASS {0} ({1:0.0} s)' -f $label, ((Get-Date) - $began).TotalSeconds) -ForegroundColor Green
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

# Also after a failed step; only ever the files this run made.
foreach ($file in $script:madeFiles) { Adb shell "rm -f '$file'" }
Restore-Animations
Exit-Root
Stop-Reader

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
    Write-Host 'The run stopped early: delete any test data it left (a new count, "Smoke Count", "Smoke Two", "Smoke Group",'
    Write-Host 'its reminder or its sankalpa) by hand, and set "Count with volume keys", "Click sound", the theme and'
    Write-Host 'the lotus back if they changed.'
    exit 1
}
Write-Host "All $($steps.Count) steps passed." -ForegroundColor Green
exit 0
