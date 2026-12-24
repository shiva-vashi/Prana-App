<#
.SYNOPSIS
    One-shot, idempotent developer setup for the Prana App
    (Kotlin Multiplatform + Compose Multiplatform, Android-first).

.DESCRIPTION
    Takes a fresh Windows 10/11 machine from zero to a built - and optionally
    running - app. Every step is self-contained and safe to re-run:

        1. Verify prerequisites (winget, git, PowerShell).
        2. Install JDK 17 (Microsoft OpenJDK) and set JAVA_HOME.
        3. Install the Android command-line tools.
        4. Install SDK packages (platform-tools, platform 37.2, build-tools) and
           accept all licenses; set ANDROID_HOME.
        5. Write local.properties (gitignored, machine-specific).
        6. Build the debug APK.
        7. (optional, -WithEmulator) install an emulator + system image, create
           an AVD, boot it, install and launch the app.
        8. Print a verification summary.

    Re-running skips anything already present. Nothing here needs the repo's
    Gradle wrapper to be regenerated - gradlew/gradlew.bat and the wrapper jar
    are committed.

.PARAMETER SkipBuild
    Set up the toolchain but do not run the Gradle build.

.PARAMETER WithEmulator
    Also install an emulator + system image, create the AVD, boot it, and
    install + launch the app. First run downloads ~4 GB.

.PARAMETER SdkRoot
    Override the Android SDK location (default: %LOCALAPPDATA%\Android\Sdk).

.EXAMPLE
    pwsh -ExecutionPolicy Bypass -File .\deployments\setup\setup.ps1

.EXAMPLE
    pwsh -ExecutionPolicy Bypass -File .\deployments\setup\setup.ps1 -WithEmulator

.NOTES
    Needs PowerShell 7 (pwsh): winget install Microsoft.PowerShell
    The JDK install triggers a UAC elevation prompt - approve it.
#>
#Requires -Version 7.0
[CmdletBinding()]
param(
    [switch]$SkipBuild,
    [switch]$WithEmulator,
    [string]$SdkRoot = "$env:LOCALAPPDATA\Android\Sdk"
)

$ErrorActionPreference = "Stop"
# This script lives in deployments/setup/ - the repo root is two levels up.
$root = (Resolve-Path "$PSScriptRoot\..\..").Path

# ---- Pinned versions (keep in sync with gradle/libs.versions.toml) ----------
$PLATFORM      = "platforms;android-37.2"
$BUILD_TOOLS   = "build-tools;36.0.0"   # AGP 9.5's default; nothing sets buildToolsVersion
$SYSTEM_IMAGE  = "system-images;android-37.2;google_apis;x86_64"
$AVD_NAME      = "prana_pixel"
$AVD_DEVICE    = "pixel_6"
$CMDLINE_URL   = "https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip"
$APK           = "$root\androidApp\build\outputs\apk\debug\androidApp-debug.apk"
$APP_ID        = "com.shivavashi.prana.dev"   # debug has the .dev suffix
$ACTIVITY      = "com.shivavashi.prana.MainActivity"

function Write-Step($msg) { Write-Host "`n==> $msg" -ForegroundColor Cyan }
function Write-Ok($msg)   { Write-Host "    [ok] $msg" -ForegroundColor Green }
function Write-Info($msg) { Write-Host "    $msg" -ForegroundColor Gray }
function Fail($msg)       { Write-Host "`n[FAILED] $msg" -ForegroundColor Red; exit 1 }

# ============================================================================
# 1. Prerequisites
# ============================================================================
Write-Step "Checking prerequisites"
if (-not (Get-Command winget -ErrorAction SilentlyContinue)) {
    Fail "winget not found. Install 'App Installer' from the Microsoft Store, then re-run."
}
Write-Ok "winget present"
if (-not (Get-Command git -ErrorAction SilentlyContinue)) {
    Write-Info "git not found - installing Git for Windows..."
    winget install --id Git.Git --accept-package-agreements --accept-source-agreements --disable-interactivity -e
}
Write-Ok "git present"
Write-Info "PowerShell edition: $($PSVersionTable.PSEdition) $($PSVersionTable.PSVersion)"

# ============================================================================
# 2. JDK 17
# ============================================================================
Write-Step "Ensuring JDK 17 (Microsoft OpenJDK)"
function Find-Jdk17 {
    Get-ChildItem "$env:ProgramFiles\Microsoft" -Directory -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -like "jdk-17*" } |
        Sort-Object Name -Descending | Select-Object -First 1
}
$jdk = Find-Jdk17
if (-not $jdk) {
    Write-Info "Installing Microsoft.OpenJDK.17 (expect a UAC prompt)..."
    winget install --id Microsoft.OpenJDK.17 --accept-package-agreements --accept-source-agreements --disable-interactivity -e
    $jdk = Find-Jdk17
    if (-not $jdk) { Fail "JDK 17 still not found after install." }
}
$env:JAVA_HOME = $jdk.FullName
[Environment]::SetEnvironmentVariable("JAVA_HOME", $jdk.FullName, "User")
$javaExe = "$($jdk.FullName)\bin\java.exe"
if (-not (Test-Path $javaExe)) { Fail "java.exe not found under $($jdk.FullName)." }
Write-Ok "JAVA_HOME = $($jdk.FullName)"
Write-Info ((& $javaExe -version 2>&1) -join " ")

# ============================================================================
# 3. Android command-line tools
# ============================================================================
Write-Step "Ensuring Android command-line tools"
$sdk = $SdkRoot
$sdkmanager = "$sdk\cmdline-tools\latest\bin\sdkmanager.bat"
$avdmanager = "$sdk\cmdline-tools\latest\bin\avdmanager.bat"
if (-not (Test-Path $sdkmanager)) {
    Write-Info "Downloading command-line tools..."
    $tmp = "$env:TEMP\cmdline-tools.zip"
    New-Item -ItemType Directory -Force -Path "$sdk\cmdline-tools" | Out-Null
    Invoke-WebRequest $CMDLINE_URL -OutFile $tmp -UseBasicParsing
    Expand-Archive -Path $tmp -DestinationPath "$sdk\cmdline-tools" -Force
    if (Test-Path "$sdk\cmdline-tools\cmdline-tools") {
        if (Test-Path "$sdk\cmdline-tools\latest") { Remove-Item "$sdk\cmdline-tools\latest" -Recurse -Force }
        Rename-Item "$sdk\cmdline-tools\cmdline-tools" "latest" -Force
    }
    Remove-Item $tmp -Force
}
if (-not (Test-Path $sdkmanager)) { Fail "sdkmanager not found at $sdkmanager." }
$env:ANDROID_HOME     = $sdk
$env:ANDROID_SDK_ROOT = $sdk
[Environment]::SetEnvironmentVariable("ANDROID_HOME", $sdk, "User")
[Environment]::SetEnvironmentVariable("ANDROID_SDK_ROOT", $sdk, "User")
Write-Ok "ANDROID_HOME = $sdk"

# ============================================================================
# 4. SDK packages + licenses
# ============================================================================
Write-Step "Accepting SDK licenses"
# Feed plenty of 'y' answers; sdkmanager asks once per outstanding license.
("y`n" * 100) | & $sdkmanager --licenses --sdk_root="$sdk" | Out-Null
Write-Ok "licenses accepted"

Write-Step "Installing SDK packages ($PLATFORM, $BUILD_TOOLS, platform-tools)"
("y`n" * 100) | & $sdkmanager --sdk_root="$sdk" "platform-tools" $PLATFORM $BUILD_TOOLS | Out-Null
foreach ($p in @("$sdk\platform-tools\adb.exe", "$sdk\platforms\android-37.2", "$sdk\build-tools\36.0.0")) {
    if (-not (Test-Path $p)) { Fail "Expected SDK component missing: $p" }
}
Write-Ok "platform-tools + platform 37.2 + build-tools 36 installed"

# ============================================================================
# 5. local.properties
# ============================================================================
Write-Step "Writing local.properties"
# Forward slashes are valid on Windows and avoid .properties backslash-escaping.
"sdk.dir=$($sdk -replace '\\','/')" | Set-Content "$root\local.properties" -Encoding ascii
Write-Ok "local.properties -> $root\local.properties"

# ============================================================================
# 6. Build
# ============================================================================
if (-not $SkipBuild) {
    Write-Step "Building debug APK (gradlew assembleDebug)"
    Push-Location $root
    try {
        & "$root\gradlew.bat" assembleDebug --no-daemon --console=plain
        if ($LASTEXITCODE -ne 0) { Fail "Gradle build failed (exit $LASTEXITCODE)." }
    } finally { Pop-Location }
    if (-not (Test-Path $APK)) { Fail "Build reported success but APK not found at $APK." }
    Write-Ok "APK -> $APK ($([math]::Round((Get-Item $APK).Length/1MB,1)) MB)"
}

# ============================================================================
# 7. Emulator (optional)
# ============================================================================
if ($WithEmulator) {
    if (-not (Test-Path $APK)) { Fail "No APK at $APK. Run again without -SkipBuild." }
    Write-Step "Installing emulator + system image ($SYSTEM_IMAGE)"
    ("y`n" * 100) | & $sdkmanager --sdk_root="$sdk" "emulator" $SYSTEM_IMAGE | Out-Null
    # Integrity check: a truncated download leaves no system.img. Repair once.
    $imgDir = "$sdk\system-images\android-37.2\google_apis\x86_64"
    if (-not (Test-Path "$imgDir\system.img")) {
        Write-Info "system.img missing (truncated download) - repairing..."
        Remove-Item "$sdk\system-images\android-37.2" -Recurse -Force -ErrorAction SilentlyContinue
        ("y`n" * 100) | & $sdkmanager --sdk_root="$sdk" $SYSTEM_IMAGE | Out-Null
    }
    if (-not (Test-Path "$imgDir\system.img")) { Fail "system image incomplete at $imgDir." }
    if (-not (Test-Path "$sdk\emulator\emulator.exe")) { Fail "emulator.exe not installed." }
    Write-Ok "emulator + system image ready"

    Write-Step "Creating AVD '$AVD_NAME'"
    $haveAvd = (& $avdmanager list avd 2>$null) -match "Name:\s*$AVD_NAME\s*$"
    if (-not $haveAvd) {
        "no" | & $avdmanager create avd -n $AVD_NAME -k $SYSTEM_IMAGE -d $AVD_DEVICE --force
        # The default 800 MB of storage is too small to install the app on Android 17.
        $avdConfig = "$HOME\.android\avd\$AVD_NAME.avd\config.ini"
        (Get-Content $avdConfig) -replace '^disk\.dataPartition\.size=.*', 'disk.dataPartition.size=6442450944' |
            Set-Content $avdConfig -Encoding ascii
    }
    # Older avdmanagers can't read "37.2" and write android-0: the emulator then crashes on graphics.
    $avdIni = "$HOME\.android\avd\$AVD_NAME.ini"
    if ((Test-Path $avdIni) -and (Select-String -Path $avdIni -Pattern '^target=android-0\s*$' -Quiet)) {
        [IO.File]::WriteAllText($avdIni, ([IO.File]::ReadAllText($avdIni) -replace '(?m)^target=[^\r\n]*', 'target=android-37.2'))
    }
    Write-Ok "AVD '$AVD_NAME' present"

    Write-Step "Booting emulator and launching app"
    $adb = "$sdk\platform-tools\adb.exe"
    & $adb start-server | Out-Null
    # Always this emulator, never a phone that happens to be connected.
    function Get-Serial {
        foreach ($line in & $adb devices) {
            if ($line -match '^(emulator-\d+)\s+device') {
                $serial = $Matches[1]
                if ("$(& $adb -s $serial emu avd name 2>$null | Select-Object -First 1)".Trim() -eq $AVD_NAME) { return $serial }
            }
        }
    }
    if (-not (Get-Serial)) {
        Start-Process "$sdk\emulator\emulator.exe" -ArgumentList "-avd",$AVD_NAME,"-no-snapshot","-no-boot-anim","-gpu","auto"
    }
    Write-Info "Waiting for Android to finish booting (up to 5 min)..."
    $deadline = (Get-Date).AddMinutes(5)
    do {
        Start-Sleep 3
        $serial = Get-Serial
        $booted = if ($serial) { "$(& $adb -s $serial shell getprop sys.boot_completed 2>$null)".Trim() }
    } until ($booted -eq "1" -or (Get-Date) -gt $deadline)
    if ($booted -ne "1") { Fail "Emulator did not finish booting. Check virtualization (see docs/guides/setup-windows.md, Troubleshooting)." }
    Write-Ok "emulator booted"

    & $adb -s $serial install -r $APK
    if ($LASTEXITCODE -ne 0) { Fail "Could not install the app on $serial." }
    # `am start` can report an error and still exit with 0.
    $launch = (& $adb -s $serial shell am start -n "$APP_ID/$ACTIVITY" 2>&1) -join "`n"
    if ($LASTEXITCODE -ne 0 -or $launch -match '(?m)^Error') { Fail "Could not launch the app: $launch" }
    Write-Ok "app installed and launched ($APP_ID)"
}

# ============================================================================
# 8. Summary
# ============================================================================
Write-Step "Setup complete - summary"
Write-Info "JAVA_HOME     = $env:JAVA_HOME"
Write-Info "ANDROID_HOME  = $env:ANDROID_HOME"
if (-not $SkipBuild) { Write-Info "APK           = $APK" }
Write-Host ""
Write-Host "Next:" -ForegroundColor Yellow
Write-Host "  - Open this folder in Android Studio and press Run, or" -ForegroundColor Yellow
Write-Host "  - Re-run with -WithEmulator to launch on an emulator, or" -ForegroundColor Yellow
Write-Host "  - .\deployments\phone\phone.ps1 install   (the release build, on your phone)" -ForegroundColor Yellow
Write-Host "`nNote: open a NEW terminal so the persisted JAVA_HOME/ANDROID_HOME take effect." -ForegroundColor DarkGray
