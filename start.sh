#!/bin/sh
#
# Backupbeacon launcher. Serves the prebuilt fat jar on 0.0.0.0:$PORT (default 8080) in the
# foreground so a supervisor keeps it alive. If the jar is missing (for example on a warm container
# where the install phase was skipped) it is built first — boot never serves a half-built app.
#
set -eu
cd "$(dirname "$0")"

PORT="${PORT:-8080}"
export PORT

mkdir -p data

JAR="$(ls -S build/libs/*-all.jar 2>/dev/null | head -1 || true)"
if [ -z "$JAR" ]; then
    echo "==> No jar found, building it first"
    if command -v gradle >/dev/null 2>&1; then
        gradle --no-daemon -q -DskipTests build
    elif [ -f "./gradlew" ]; then
        sh ./gradlew --no-daemon -q -DskipTests build
    else
        echo "ERROR: neither gradle nor ./gradlew is available; run install.sh first." >&2
        exit 1
    fi
    JAR="$(ls -S build/libs/*-all.jar 2>/dev/null | head -1 || true)"
fi

if [ -z "$JAR" ]; then
    echo "ERROR: no runnable jar in build/libs." >&2
    exit 1
fi

echo "==> Backupbeacon starting on http://0.0.0.0:${PORT} (jar: ${JAR})"
exec java ${JAVA_OPTS:-} -jar "$JAR"
