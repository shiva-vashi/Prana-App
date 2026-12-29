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
  crash log must be empty. The last lines say when the run started and ended, and how long it took.

  It always closes the emulator first, if it is running, and starts it again
  without its snapshot (-no-snapshot-load), because a tired one makes steps fail.

  It clears the debug app's data on the emulator and doesn't put it back: every
  part starts with an empty app. The first part, Backups, restores the files in
  smoke/backups: one with test data of every kind, and an empty one.

  The steps come in parts that don't need each other, so -Part can run only the
  ones a change touches.

  It also adds a reminder, fires its alarm and removes it again. Only the
  system may fire the alarm, so that step runs adb as root, which needs a
  'google_apis' image, not a Play Store one.

  It backs up to a file in Downloads, restores it, tries it again damaged, and
  deletes it.

  The Widget part adds the debug app's widget to the launcher if it isn't there.
  Its size is put back at the end.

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
    [ValidateSet('Backups', 'Cleanup', 'Core', 'Links', 'Settings', 'Breathe', 'Silence', 'Sankalpa', 'Lotus', 'Reminders', 'Shortcuts', 'Widget')]
    [string[]]$Part = @('Backups', 'Cleanup', 'Core', 'Links', 'Settings', 'Breathe', 'Silence', 'Sankalpa', 'Lotus', 'Reminders', 'Shortcuts', 'Widget'),
    [int]$TimeoutSeconds = 8
)

$ErrorActionPreference = 'Stop'
$runStarted = Get-Date
$root = (Resolve-Path "$PSScriptRoot\..\..").Path
$pkg = 'com.shivavashi.prana.dev'
$outDir = Join-Path $PSScriptRoot 'out'
$readerSource = Join-Path $PSScriptRoot 'ScreenReader.java'

# --- The functions and the steps ----------------------------------------------
# These files only define things, so they are loaded before anything is done. The paths, the serial and so on that they use
# are set in this file.
. "$PSScriptRoot\smoke\device.ps1"
. "$PSScriptRoot\smoke\reader.ps1"
. "$PSScriptRoot\smoke\screen.ps1"
. "$PSScriptRoot\smoke\app.ps1"
. "$PSScriptRoot\smoke\actions.ps1"
. "$PSScriptRoot\smoke\backup.ps1"
. "$PSScriptRoot\smoke\counts.ps1"
. "$PSScriptRoot\smoke\reminders.ps1"
. "$PSScriptRoot\smoke\shortcuts.ps1"
. "$PSScriptRoot\smoke\widget.ps1"
# shared.ps1 first: the others use what is in it.
. "$PSScriptRoot\smoke\steps\shared.ps1"
. "$PSScriptRoot\smoke\steps\backups.ps1"
. "$PSScriptRoot\smoke\steps\cleanup.ps1"
. "$PSScriptRoot\smoke\steps\core.ps1"
. "$PSScriptRoot\smoke\steps\links.ps1"
. "$PSScriptRoot\smoke\steps\settings.ps1"
. "$PSScriptRoot\smoke\steps\breathe.ps1"
. "$PSScriptRoot\smoke\steps\silence.ps1"
. "$PSScriptRoot\smoke\steps\sankalpa.ps1"
. "$PSScriptRoot\smoke\steps\lotus.ps1"
. "$PSScriptRoot\smoke\steps\reminders.ps1"
. "$PSScriptRoot\smoke\steps\shortcuts.ps1"
. "$PSScriptRoot\smoke\steps\widget.ps1"

# --- SDK from local.properties (adb is not on PATH) --------------------------
$props = Join-Path $root 'local.properties'
if (-not (Test-Path $props)) { throw 'local.properties not found; open the project in Android Studio once or set sdk.dir.' }
$sdkLine = Get-Content $props | Where-Object { $_ -match '^\s*sdk\.dir\s*=' } | Select-Object -First 1
if (-not $sdkLine) { throw 'sdk.dir is missing from local.properties.' }
$sdk = ($sdkLine -replace '^\s*sdk\.dir\s*=\s*', '') -replace '\\:', ':' -replace '\\\\', '\'
$adbExe = Join-Path $sdk 'platform-tools\adb.exe'
$emulatorExe = Join-Path $sdk 'emulator\emulator.exe'

# --- Start the emulator afresh; never a physical device -----------------------
# One that has run for a while gets slow, and steps then fail for no reason.
Stop-Emulator
$serial = Start-Emulator
if ($serial -notmatch '^emulator-\d+$') { throw "Refusing to run on '$serial': not an emulator." }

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
Open-App

# --- Start the screen reader --------------------------------------------------
$readerDex = Build-ScreenReader
$readerPath = '/data/local/tmp/prana-reader.dex'
Adb push $readerDex $readerPath *> $null
$screenSize = [regex]::Match((Adb shell wm size | Out-String), '\d+x\d+').Value

# The animations, to put them back at the end.
$scalesBefore = @{}
foreach ($a in $animationScales) { $scalesBefore[$a] = "$(Adb shell settings get global $a)".Trim() }

$parts = [ordered]@{
    Backups = $backups; Cleanup = $cleanup; Core = $core; Links = $links; Settings = $settingsPage; Breathe = $breathe; Silence = $silence; Sankalpa = $sankalpa; Lotus = $lotus; Reminders = $reminders
    Shortcuts = $shortcuts; Widget = $widget
}
# In the order above, whatever order they were asked for in.
$steps = @($parts.Keys | Where-Object { $_ -in $Part } | ForEach-Object { $parts[$_] })

# --- Run ---------------------------------------------------------------------
$failed = 0
$i = 0
$script:backupFile = $null
$script:madeFiles = @()
$script:isRoot = $false
$script:widgetBefore = $null
$script:exactBefore = $null
# Before anything is changed: it fails while something else reads the screen, and then nothing would be put back.
$null = Get-Nodes
try {
    Clear-AppData
    Set-Animations $false
    Restart-App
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
} finally {
    # Also after a failed step or Ctrl+C. Only ever the files this run made.
    foreach ($file in $script:madeFiles) { Adb shell "rm -f '$file'" }
    try { Restore-WidgetSize } catch { Write-Host "Resize the widget by hand: $($_.Exception.Message)." -ForegroundColor Red }
    Restore-Animations
    Restore-ExactAlarms
    Exit-Root
    Stop-Reader
}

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
} else {
    Write-Host "All $($steps.Count) steps passed." -ForegroundColor Green
}

# --- Summary -----------------------------------------------------------------
$runEnded = Get-Date
Write-Host ('Started:  {0:yyyy-MM-dd HH:mm:ss}' -f $runStarted)
Write-Host ('Ended:    {0:yyyy-MM-dd HH:mm:ss}' -f $runEnded)
Write-Host ('Duration: {0:hh\:mm\:ss}' -f ($runEnded - $runStarted))
if ($failed) { exit 1 }
exit 0
