# The emulator: finding it, and every command to it. smoke-test.ps1 loads this file; it does nothing by itself.
# $adbExe, $Avd and $serial are set there; $serial is only ever an emulator.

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

# Every command may change the screen, so what was read before it no longer counts (see Get-Screen).
$script:screen = $null
$script:raw = $null
function Adb {
    $script:screen = $null
    $script:raw = $null
    & $adbExe -s $serial @args
}

# Animations only make every step wait. Breathe turns them on again, because its circle follows them.
$animationScales = 'window_animation_scale', 'transition_animation_scale', 'animator_duration_scale'
function Set-Animations([bool]$on) { foreach ($a in $animationScales) { Adb shell settings put global $a ([int]$on) } }
function Restore-Animations {
    foreach ($a in $animationScales) {
        if ($scalesBefore[$a] -eq 'null') { Adb shell settings delete global $a | Out-Null }
        else { Adb shell settings put global $a $scalesBefore[$a] }
    }
}

# Whether the app's window is the one keeping the screen on.
function Test-ScreenKeptOn {
    (Adb shell dumpsys window | Out-String) -match "mHoldScreenWindow=Window\{[^}\n]* $([regex]::Escape($pkg))/"
}
