#!/usr/bin/env sh
set -eu

DIR="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
cd "$DIR"

echo "Building MusicBot X..."
mvn -B package

if [ ! -f "$DIR/target/musicbot-x.jar" ]; then
  echo "Build finished, but target/musicbot-x.jar was not found." >&2
  exit 1
fi

cp "$DIR/target/musicbot-x.jar" "$DIR/musicbot-x.jar"
echo "Built $DIR/musicbot-x.jar"
