# The debug app: opening, leaving and restarting it, and its data.
# smoke-test.ps1 loads this file; it does nothing by itself.

# The launcher's own intent, so an open app comes back on the page it was on.
function Open-App {
    Adb shell am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$pkg/com.shivavashi.prana.MainActivity" *> $null
}

# Goes to the home screen. The app hears of it only when Android stops it, up to a second later.
function Exit-App {
    Adb shell input keyevent 3
    $null = Wait-For 'the app to stop' {
        (Adb shell dumpsys activity activities | Out-String) -match "(?s)Hist +#\d+: ActivityRecord\{[^\n]* $([regex]::Escape($pkg))/((?!Hist +#).)*?\bstate=STOPPED"
    }
}

# As the system does to an app that isn't in front: it comes back on the page it was on, with what was typed.
function Restore-KilledApp {
    Exit-App
    $null = Wait-For 'the system to close the app' {
        Adb shell am kill $pkg
        -not "$(Adb shell pidof $pkg)".Trim()
    }
    Open-App
}

function Restart-App {
    Adb shell am force-stop $pkg
    Open-App
    # Usually 2 seconds, but the emulator's graphics can stall for half a minute while an app starts.
    $null = Wait-For 'Home' { Find-Node @(Get-Nodes) 'Calm breathing and Om' } -Seconds 60
}

# --- The app's data -----------------------------------------------------------
# All of it: its database, its settings with the widget's buttons, its files, and a waiting crash report.
$dataDirs = 'databases shared_prefs files cache/crash'
$savedData = 'before-smoke.tar'
function Invoke-AsApp([string]$command) {
    Adb shell "run-as $pkg sh -c '$command'"
    if ($LASTEXITCODE -ne 0) { throw "the app's data: '$command' failed" }
}

# Puts the emulator's own data aside, inside the app's folder. The archive gets its name only once it is complete.
function Save-AppData {
    Adb shell am force-stop $pkg
    Adb shell "run-as $pkg ls $savedData" *> $null
    if ($LASTEXITCODE -eq 0) {
        Write-Host "The last run was stopped before it put the app's data back. This run keeps that data and puts it back."
        return
    }
    Invoke-AsApp "mkdir -p $dataDirs && tar cf $savedData.new $dataDirs && mv $savedData.new $savedData"
}

# As after a new install, so that the steps find what they were written for. Stopping the app also removes its alarms.
function Clear-AppData {
    Adb shell am force-stop $pkg
    Invoke-AsApp "test -f $savedData && rm -rf $dataDirs"
}

function Restore-AppData {
    Clear-AppData
    Invoke-AsApp "tar xf $savedData && rm $savedData"
    # It draws the widget and sets the reminders' alarms again.
    Open-App
}
