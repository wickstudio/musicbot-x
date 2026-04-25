#!/usr/bin/env sh
set -eu

DIR="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
JAR="$DIR/musicbot-x.jar"

if [ ! -f "$JAR" ]; then
  echo "musicbot-x.jar was not found. Build with: ./scripts/build.sh" >&2
  exit 1
fi

# Extra JVM flags can be passed through JAVA_OPTS, for example:
# JAVA_OPTS="-Dnogui=true" ./scripts/run.sh
exec java ${JAVA_OPTS:-} -jar "$JAR" "$@"
