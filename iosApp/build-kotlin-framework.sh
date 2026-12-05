#!/bin/sh
# Xcode build phase: builds the shared Kotlin code into ComposeApp.framework.
set -e

if [ "YES" = "$OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED" ]; then
    echo "Skipping Gradle build: OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED=YES"
    exit 0
fi

# Xcode doesn't read ~/.zprofile, so find JDK 17 the way deployments/setup/setup.sh installs it.
if [ -z "$JAVA_HOME" ]; then
    JAVA_HOME="$(/usr/libexec/java_home -v 17 2>/dev/null || true)"
fi
if [ -z "$JAVA_HOME" ]; then
    for jdk in /opt/homebrew/opt/openjdk@17 /usr/local/opt/openjdk@17; do
        if [ -d "$jdk" ]; then
            JAVA_HOME="$jdk/libexec/openjdk.jdk/Contents/Home"
            break
        fi
    done
fi
if [ -z "$JAVA_HOME" ]; then
    echo "error: JDK 17 not found. Run deployments/setup/setup.sh first."
    exit 1
fi
export JAVA_HOME

cd "$SRCROOT/.."
./gradlew :composeApp:embedAndSignAppleFrameworkForXcode
