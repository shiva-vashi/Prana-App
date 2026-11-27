<#
.SYNOPSIS
    One-shot developer setup for the Prana App (KMP + Compose Multiplatform).

.DESCRIPTION
    Installs the JDK and Android SDK if missing, sets JAVA_HOME / ANDROID_HOME,
    writes local.properties, and verifies the build. Safe to re-run (idempotent).

.EXAMPLE
    pwsh -ExecutionPolicy Bypass -File .\setup.ps1
#>
[CmdletBinding()]
param(
    [switch]$SkipBuild,
    [switch]$WithEmulator
)

$ErrorActionPreference = "Stop"
$root = $PSScriptRoot

function Write-Step($msg) { Write-Host "`n==> $msg" -ForegroundColor Cyan }

# --- 1. JDK 17 ---------------------------------------------------------------
Write-Step "Checking for JDK 17"
$jdk = Get-ChildItem "$env:ProgramFiles\Microsoft" -Directory -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -like "jdk-17*" } | Select-Object -First 1
if (-not $jdk) {
    Write-Host "JDK 17 not found; installing Microsoft.OpenJDK.17 via winget..."
    winget install --id Microsoft.OpenJDK.17 --accept-package-agreements --accept-source-agreements --disable-interactivity -e
    $jdk = Get-ChildItem "$env:ProgramFiles\Microsoft" -Directory |
        Where-Object { $_.Name -like "jdk-17*" } | Select-Object -First 1
}
$env:JAVA_HOME = $jdk.FullName
[Environment]::SetEnvironmentVariable("JAVA_HOME", $jdk.FullName, "User")
Write-Host "JAVA_HOME = $($jdk.FullName)"

# --- 2. Android SDK ----------------------------------------------------------
Write-Step "Checking for Android SDK"
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$sm  = "$sdk\cmdline-tools\latest\bin\sdkmanager.bat"
if (-not (Test-Path $sm)) {
    Write-Host "Command-line tools not found; downloading..."
    $tmp = "$env:TEMP\cmdline-tools.zip"
    New-Item -ItemType Directory -Force -Path "$sdk\cmdline-tools" | Out-Null
    Invoke-WebRequest "https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip" -OutFile $tmp -UseBasicParsing
    Expand-Archive -Path $tmp -DestinationPath "$sdk\cmdline-tools" -Force
    if (Test-Path "$sdk\cmdline-tools\cmdline-tools") { Rename-Item "$sdk\cmdline-tools\cmdline-tools" "latest" -Force }
    Remove-Item $tmp -Force
}
$env:ANDROID_HOME = $sdk
[Environment]::SetEnvironmentVariable("ANDROID_HOME", $sdk, "User")

Write-Step "Installing SDK packages + accepting licenses"
("y`n" * 50) | & $sm --licenses --sdk_root="$sdk" | Out-Null
& $sm --sdk_root="$sdk" "platform-tools" "platforms;android-35" "build-tools;35.0.0"
Write-Host "ANDROID_HOME = $sdk"

# --- 3. local.properties -----------------------------------------------------
Write-Step "Writing local.properties"
"sdk.dir=$($sdk -replace '\\','\\' -replace ':','\:')" | Set-Content "$root\local.properties" -Encoding ascii

# --- 4. Build ----------------------------------------------------------------
if (-not $SkipBuild) {
    Write-Step "Building debug APK (./gradlew assembleDebug)"
    Push-Location $root
    try { & "$root\gradlew.bat" assembleDebug --no-daemon } finally { Pop-Location }
}

# --- 5. Emulator (optional) --------------------------------------------------
if ($WithEmulator) {
    Write-Step "Installing emulator + system image"
    $image = "system-images;android-35;google_apis;x86_64"
    ("y`n" * 50) | & $sm --sdk_root="$sdk" "emulator" $image | Out-Null

    $am = "$sdk\cmdline-tools\latest\bin\avdmanager.bat"
    $avd = "prana_pixel"
    if (-not ((& $am list avd) -match $avd)) {
        Write-Host "Creating AVD '$avd'..."
        "no" | & $am create avd -n $avd -k $image -d pixel_6
    }
    Write-Host "Booting emulator (background)..."
    Start-Process "$sdk\emulator\emulator.exe" -ArgumentList "-avd", $avd, "-no-snapshot", "-no-boot-anim"

    $adb = "$sdk\platform-tools\adb.exe"
    & $adb wait-for-device
    Write-Host "Waiting for boot to complete..."
    do { Start-Sleep 2; $booted = (& $adb shell getprop sys.boot_completed 2>$null).Trim() } until ($booted -eq "1")
    & $adb install -r "$root\composeApp\build\outputs\apk\debug\composeApp-debug.apk"
    & $adb shell am start -n "com.shivavashi.prana.dev/com.shivavashi.prana.MainActivity"
}

Write-Host "`nSetup complete." -ForegroundColor Green
Write-Host "Open the folder in Android Studio, or run: .\gradlew.bat assembleDebug"
