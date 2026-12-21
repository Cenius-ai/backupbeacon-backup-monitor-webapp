#!/bin/sh
#
# Backupbeacon installer: compile the application, warm the dependency cache and prepare the H2
# data directory. Installs only project-level build dependencies (Gradle / Maven Central) — it never
# touches system packages, never prompts, and never starts the web server.
#
set -eu
cd "$(dirname "$0")"

echo "==> Backupbeacon install"

if ! command -v java >/dev/null 2>&1; then
    echo "ERROR: a Java 21 JDK is required (see INSTALL.md)." >&2
    exit 1
fi

JAVA_VERSION="$(java -version 2>&1 | sed -n '1s/.*version "\([0-9]*\).*/\1/p')"
case "${JAVA_VERSION:-0}" in
    ''|*[!0-9]*) JAVA_VERSION=0 ;;
esac
if [ "$JAVA_VERSION" -lt 21 ]; then
    echo "ERROR: Java 21 or newer is required, found '${JAVA_VERSION}'." >&2
    exit 1
fi

# Prefer the Gradle installed on this machine; fall back to the committed wrapper.
run_gradle() {
    if command -v gradle >/dev/null 2>&1; then
        gradle --no-daemon "$@"
    elif [ -f "./gradlew" ]; then
        sh ./gradlew "$@"
    else
        echo "ERROR: neither gradle nor ./gradlew is available." >&2
        exit 1
    fi
}

mkdir -p data

echo "==> Compiling and packaging the fat jar (run the tests separately with: gradle test)"
run_gradle -q -DskipTests build

JAR="$(ls -S build/libs/*-all.jar 2>/dev/null | head -1 || true)"
if [ -z "$JAR" ]; then
    echo "ERROR: the build did not produce a runnable jar in build/libs." >&2
    exit 1
fi

echo "==> Built ${JAR}"
echo "==> Install complete. Start the monitor with: sh start.sh"
echo "    Then open http://localhost:${PORT:-8080}/login and sign in as cenius@cenius.ai / cenius"
