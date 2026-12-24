#!/usr/bin/env bash
#
# One-shot, idempotent developer setup for the Prana App on macOS
# (Kotlin Multiplatform + Compose Multiplatform). The macOS twin of setup.ps1.
#
#   1. Verify prerequisites (Homebrew, git, Gradle wrapper).
#   2. Install JDK 17 (Homebrew openjdk@17) and set JAVA_HOME.
#   3. Install the Android command-line tools.
#   4. Install SDK packages (platform-tools, platform 37.2, build-tools) and
#      accept all licenses; set ANDROID_HOME.
#   5. Write local.properties (gitignored, machine-specific).
#   6. Check Xcode for iOS: selected, license accepted, iOS simulator runtime.
#   7. Build the debug APK (and the iOS framework once the iOS target exists).
#   8. (optional, --with-emulator) emulator + system image, AVD, boot, launch.
#   9. Print a summary.
#
# Re-running skips anything already present. JAVA_HOME / ANDROID_HOME are
# persisted to ~/.zprofile inside a marked block that is rewritten each run.
#
# Usage:
#   ./deployments/setup/setup.sh                 # toolchain + build
#   ./deployments/setup/setup.sh --with-emulator # + Android emulator, install, launch
#   ./deployments/setup/setup.sh --skip-build
#   ./deployments/setup/setup.sh --skip-ios      # don't touch Xcode
#   ./deployments/setup/setup.sh --sdk-root <path>
#
# Xcode itself must be installed from the App Store by hand; the script tells
# you if it is missing and still sets up everything else. Some Xcode steps ask
# for your Mac password (sudo).

set -euo pipefail

SKIP_BUILD=0
WITH_EMULATOR=0
SKIP_IOS=0
SDK_ROOT="$HOME/Library/Android/sdk"

while [[ $# -gt 0 ]]; do
    case "$1" in
        --skip-build) SKIP_BUILD=1 ;;
        --with-emulator) WITH_EMULATOR=1 ;;
        --skip-ios) SKIP_IOS=1 ;;
        --sdk-root) SDK_ROOT="$2"; shift ;;
        -h|--help) sed -n '2,29p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
        *) echo "Unknown option: $1 (try --help)"; exit 2 ;;
    esac
    shift
done

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"

# ---- Pinned versions (keep in sync with gradle/libs.versions.toml) ----------
PLATFORM="platforms;android-37.2"
BUILD_TOOLS="build-tools;36.0.0"   # AGP 9.5's default; nothing sets buildToolsVersion
if [[ "$(uname -m)" == "arm64" ]]; then ABI="arm64-v8a"; else ABI="x86_64"; fi
SYSTEM_IMAGE="system-images;android-37.2;google_apis;$ABI"
AVD_NAME="prana_pixel"
AVD_DEVICE="pixel_6"
CMDLINE_URL="https://dl.google.com/android/repository/commandlinetools-mac-11076708_latest.zip"
APK="$ROOT/androidApp/build/outputs/apk/debug/androidApp-debug.apk"
APP_ID="com.shivavashi.prana.dev"   # debug has the .dev suffix
ACTIVITY="com.shivavashi.prana.MainActivity"
XCODE_APP="/Applications/Xcode.app"
XCODE_STORE_URL="macappstores://apps.apple.com/app/id497799835"
PROFILE="$HOME/.zprofile"

c_cyan=$'\033[36m'; c_green=$'\033[32m'; c_gray=$'\033[90m'; c_red=$'\033[31m'; c_yellow=$'\033[33m'; c_off=$'\033[0m'
step() { printf '\n%s==> %s%s\n' "$c_cyan" "$1" "$c_off"; }
ok()   { printf '    %s[ok]%s %s\n' "$c_green" "$c_off" "$1"; }
info() { printf '    %s%s%s\n' "$c_gray" "$1" "$c_off"; }
warn() { printf '    %s[!]%s %s\n' "$c_yellow" "$c_off" "$1"; }
fail() { printf '\n%s[FAILED]%s %s\n' "$c_red" "$c_off" "$1"; exit 1; }

# sdkmanager asks once per outstanding license; `yes` dies of SIGPIPE when it
# stops reading, so the pipe's status is ignored and results are checked after.
sdk_yes() { yes 2>/dev/null | "$SDKMANAGER" --sdk_root="$SDK_ROOT" "$@" >/dev/null || true; }

# ============================================================================
# 1. Prerequisites
# ============================================================================
step "Checking prerequisites"
[[ "$(uname -s)" == "Darwin" ]] || fail "This script is for macOS. On Windows use setup.ps1."
info "macOS $(sw_vers -productVersion) on $(uname -m)"

if ! command -v brew >/dev/null 2>&1; then
    for b in /opt/homebrew/bin/brew /usr/local/bin/brew; do
        [[ -x "$b" ]] && eval "$("$b" shellenv)" && break
    done
fi
command -v brew >/dev/null 2>&1 || fail "Homebrew not found. Install it from https://brew.sh, then re-run."
ok "Homebrew $(brew --version | head -1 | awk '{print $2}')"

if ! command -v git >/dev/null 2>&1; then
    info "git not found — installing the Xcode Command Line Tools (a dialog will open)..."
    xcode-select --install || true
    fail "Finish the Command Line Tools install, then re-run."
fi
ok "git present"

chmod +x "$ROOT/gradlew"
ok "Gradle wrapper executable"

# ============================================================================
# 2. JDK 17
# ============================================================================
step "Ensuring JDK 17 (Homebrew openjdk@17)"
if ! brew list --versions openjdk@17 >/dev/null 2>&1; then
    info "Installing openjdk@17..."
    brew install openjdk@17
fi
# The opt/ symlink survives patch upgrades, so it is safe to persist.
JAVA_HOME="$(brew --prefix)/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home"
[[ -x "$JAVA_HOME/bin/java" ]] || fail "java not found under $JAVA_HOME."
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"
ok "JAVA_HOME = $JAVA_HOME"
info "$("$JAVA_HOME/bin/java" -version 2>&1 | head -1)"

# ============================================================================
# 3. Android command-line tools
# ============================================================================
step "Ensuring Android command-line tools"
SDKMANAGER="$SDK_ROOT/cmdline-tools/latest/bin/sdkmanager"
AVDMANAGER="$SDK_ROOT/cmdline-tools/latest/bin/avdmanager"
if [[ ! -x "$SDKMANAGER" ]]; then
    info "Downloading command-line tools..."
    tmp="$(mktemp -d)"
    curl -fL --progress-bar "$CMDLINE_URL" -o "$tmp/cmdline-tools.zip"
    unzip -q "$tmp/cmdline-tools.zip" -d "$tmp"
    mkdir -p "$SDK_ROOT/cmdline-tools"
    rm -rf "$SDK_ROOT/cmdline-tools/latest"
    # sdkmanager requires the tools under cmdline-tools/latest/
    mv "$tmp/cmdline-tools" "$SDK_ROOT/cmdline-tools/latest"
    rm -rf "$tmp"
fi
[[ -x "$SDKMANAGER" ]] || fail "sdkmanager not found at $SDKMANAGER."
export ANDROID_HOME="$SDK_ROOT"
export ANDROID_SDK_ROOT="$SDK_ROOT"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
ok "ANDROID_HOME = $SDK_ROOT"

# ============================================================================
# 4. SDK packages + licenses
# ============================================================================
step "Accepting SDK licenses"
sdk_yes --licenses
ok "licenses accepted"

step "Installing SDK packages ($PLATFORM, $BUILD_TOOLS, platform-tools)"
sdk_yes "platform-tools" "$PLATFORM" "$BUILD_TOOLS"
for p in "$SDK_ROOT/platform-tools/adb" "$SDK_ROOT/platforms/android-37.2" "$SDK_ROOT/build-tools/36.0.0"; do
    [[ -e "$p" ]] || fail "Expected SDK component missing: $p"
done
ok "platform-tools + platform 37.2 + build-tools 36 installed"

# ============================================================================
# 5. local.properties + shell profile
# ============================================================================
step "Writing local.properties"
props="$ROOT/local.properties"
touch "$props"
{ grep -v '^sdk\.dir=' "$props" || true; printf 'sdk.dir=%s\n' "$SDK_ROOT"; } > "$props.tmp"
cat "$props.tmp" > "$props" && rm -f "$props.tmp"
ok "local.properties -> $props"

step "Persisting JAVA_HOME / ANDROID_HOME in $PROFILE"
begin="# >>> prana setup >>>"
end="# <<< prana setup <<<"
touch "$PROFILE"
if grep -qxF "$begin" "$PROFILE" && ! grep -qxF "$end" "$PROFILE"; then
    fail "$PROFILE has '$begin' but no '$end'. Fix or remove that block by hand, then re-run."
fi
tmp_profile="$(mktemp)"
awk -v b="$begin" -v e="$end" '$0==b{skip=1} !skip{print} $0==e{skip=0}' "$PROFILE" > "$tmp_profile"
{
    echo "$begin"
    echo "export JAVA_HOME=\"$JAVA_HOME\""
    echo "export ANDROID_HOME=\"$SDK_ROOT\""
    echo "export ANDROID_SDK_ROOT=\"$SDK_ROOT\""
    echo "export PATH=\"\$JAVA_HOME/bin:\$ANDROID_HOME/platform-tools:\$ANDROID_HOME/emulator:\$PATH\""
    echo "$end"
} >> "$tmp_profile"
# Write through instead of mv: keeps a symlinked profile and its permissions.
cat "$tmp_profile" > "$PROFILE"
rm -f "$tmp_profile"
ok "profile updated"

# ============================================================================
# 6. Xcode (iOS)
# ============================================================================
IOS_READY=0
if [[ $SKIP_IOS -eq 0 ]]; then
    step "Checking Xcode for iOS builds"
    if [[ ! -d "$XCODE_APP" ]]; then
        warn "Xcode is not installed. iOS builds need the full Xcode app (~13 GB);"
        warn "the Command Line Tools alone are not enough."
        warn "Install it from the App Store, open it once, then re-run this script:"
        warn "  open '$XCODE_STORE_URL'"
    else
        dev_dir="$XCODE_APP/Contents/Developer"
        if [[ "$(xcode-select -p 2>/dev/null)" != "$dev_dir" ]]; then
            info "Pointing xcode-select at $XCODE_APP (asks for your password)..."
            sudo xcode-select -s "$dev_dir"
        fi
        ok "xcode-select -> $dev_dir"
        info "$(xcodebuild -version | tr '\n' ' ')"

        if ! xcodebuild -license check >/dev/null 2>&1; then
            info "Accepting the Xcode license (asks for your password)..."
            sudo xcodebuild -license accept
        fi
        ok "Xcode license accepted"

        if ! xcodebuild -checkFirstLaunchStatus >/dev/null 2>&1; then
            info "Installing Xcode's first-launch components..."
            sudo xcodebuild -runFirstLaunch
        fi
        ok "Xcode components installed"

        if ! xcrun simctl list runtimes 2>/dev/null | grep -q '^iOS'; then
            info "No iOS simulator runtime — downloading one (several GB)..."
            xcodebuild -downloadPlatform iOS
        fi
        xcrun simctl list runtimes | grep -q '^iOS' || fail "iOS simulator runtime still missing."
        ok "$(xcrun simctl list runtimes | grep '^iOS' | tail -1 | cut -d'(' -f1 | sed 's/ *$//') simulator runtime"
        IOS_READY=1
    fi
fi

# ============================================================================
# 7. Build
# ============================================================================
IOS_WIRED=0
compgen -G "$ROOT/iosApp/*.xcodeproj" >/dev/null && IOS_WIRED=1

if [[ $SKIP_BUILD -eq 0 ]]; then
    step "Building debug APK (gradlew assembleDebug)"
    (cd "$ROOT" && ./gradlew assembleDebug --console=plain) || fail "Gradle build failed."
    [[ -f "$APK" ]] || fail "Build reported success but APK not found at $APK."
    ok "APK -> $APK ($(du -h "$APK" | cut -f1))"

    if [[ $IOS_READY -eq 1 && $IOS_WIRED -eq 1 ]]; then
        step "Building iOS simulator framework"
        (cd "$ROOT" && ./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64 --console=plain) \
            || fail "iOS framework build failed."
        ok "ComposeApp.framework built"
    elif [[ $IOS_READY -eq 1 ]]; then
        info "iOS target not wired up yet (iosApp/ has no Xcode project) — see docs/guides/setup-mac.md."
    fi
fi

# ============================================================================
# 8. Emulator (optional)
# ============================================================================
if [[ $WITH_EMULATOR -eq 1 ]]; then
    step "Installing emulator + system image ($SYSTEM_IMAGE)"
    sdk_yes "emulator" "$SYSTEM_IMAGE"
    img_dir="$SDK_ROOT/system-images/android-37.2/google_apis/$ABI"
    if [[ ! -f "$img_dir/system.img" ]]; then
        info "system.img missing (truncated download) — repairing..."
        rm -rf "$img_dir"
        sdk_yes "$SYSTEM_IMAGE"
    fi
    [[ -f "$img_dir/system.img" ]] || fail "system image incomplete at $img_dir."
    [[ -x "$SDK_ROOT/emulator/emulator" ]] || fail "emulator not installed."
    ok "emulator + system image ready"

    step "Creating AVD '$AVD_NAME'"
    if ! "$AVDMANAGER" list avd 2>/dev/null | grep -q "Name: *$AVD_NAME\$"; then
        echo "no" | "$AVDMANAGER" create avd -n "$AVD_NAME" -k "$SYSTEM_IMAGE" -d "$AVD_DEVICE" --force >/dev/null
        # The default 800 MB of storage is too small to install the app on Android 17.
        avd_config="$HOME/.android/avd/$AVD_NAME.avd/config.ini"
        sed -i.bak 's/^disk\.dataPartition\.size=.*/disk.dataPartition.size=6442450944/' "$avd_config"
        rm -f "$avd_config.bak"
    fi
    # Older avdmanagers can't read "37.2" and write android-0: the emulator then crashes on graphics.
    avd_ini="$HOME/.android/avd/$AVD_NAME.ini"
    if grep -q '^target=android-0[[:space:]]*$' "$avd_ini" 2>/dev/null; then
        sed -i.bak 's/^target=.*/target=android-37.2/' "$avd_ini"
        rm -f "$avd_ini.bak"
    fi
    ok "AVD '$AVD_NAME' present"

    step "Booting emulator and launching app"
    ADB="$SDK_ROOT/platform-tools/adb"
    "$ADB" start-server >/dev/null
    # Always this emulator, never a phone that happens to be connected.
    find_serial() {
        local serial
        for serial in $("$ADB" devices | awk '/^emulator-[0-9]+[[:space:]]+device/ {print $1}'); do
            if [[ "$("$ADB" -s "$serial" emu avd name 2>/dev/null | head -1 | tr -d '\r')" == "$AVD_NAME" ]]; then
                echo "$serial"
                return
            fi
        done
    }
    if [[ -z "$(find_serial)" ]]; then
        nohup "$SDK_ROOT/emulator/emulator" -avd "$AVD_NAME" -no-snapshot -no-boot-anim -gpu auto \
            >/dev/null 2>&1 &
    fi
    info "Waiting for Android to finish booting (up to 5 min)..."
    booted=""
    serial=""
    deadline=$((SECONDS + 300))
    until [[ "$booted" == "1" || $SECONDS -gt $deadline ]]; do
        sleep 3
        serial="$(find_serial)"
        [[ -n "$serial" ]] || continue
        booted="$("$ADB" -s "$serial" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r[:space:]' || true)"
    done
    [[ "$booted" == "1" ]] || fail "Emulator did not finish booting."
    ok "emulator booted"

    "$ADB" -s "$serial" install -r "$APK"
    "$ADB" -s "$serial" shell am start -n "$APP_ID/$ACTIVITY"
    ok "app installed and launched ($APP_ID)"
fi

# ============================================================================
# 9. Summary
# ============================================================================
step "Setup complete — summary"
info "JAVA_HOME     = $JAVA_HOME"
info "ANDROID_HOME  = $SDK_ROOT"
[[ $SKIP_BUILD -eq 0 ]] && info "APK           = $APK"
if [[ $SKIP_IOS -eq 1 ]]; then
    info "iOS           = skipped"
elif [[ $IOS_READY -eq 1 ]]; then
    info "iOS           = Xcode ready"
else
    info "iOS           = Xcode missing (install from the App Store, re-run)"
fi
echo
printf '%sNext:%s\n' "$c_yellow" "$c_off"
if [[ $IOS_READY -eq 1 && $IOS_WIRED -eq 1 ]]; then
    printf '%s  - open iosApp/iosApp.xcodeproj and press Run (⌘R)%s\n' "$c_yellow" "$c_off"
fi
printf '%s  - re-run with --with-emulator to launch on an Android emulator, or%s\n' "$c_yellow" "$c_off"
printf '%s  - see docs/guides/install-on-phone.md to put the release build on a phone%s\n' "$c_yellow" "$c_off"
printf '\n%sNote: open a NEW terminal so the JAVA_HOME/ANDROID_HOME in %s take effect.%s\n' "$c_gray" "$PROFILE" "$c_off"
