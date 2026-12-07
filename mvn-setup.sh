#!/usr/bin/env sh
# One-time Maven user settings installer (Linux/macOS)
# Copies maven-settings.xml (nexus read account) to ~/.m2/settings.xml with backup.
set -e
DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
SRC="$DIR/maven-settings.xml"
M2="${HOME}/.m2"
DST="${M2}/settings.xml"

if [ ! -f "$SRC" ]; then
    echo "maven-settings.xml not found next to this script"
    exit 1
fi
mkdir -p "$M2"
if [ -f "$DST" ]; then
    BAK="${DST}.bak-$(date +%Y%m%d%H%M%S)"
    cp "$DST" "$BAK"
    echo "backup existing settings -> $BAK"
fi
cp "$SRC" "$DST"
echo "installed: ~/.m2/settings.xml (nexus read account maven-guest)"
echo "done. Maven builds can now resolve com.huidiandian artifacts from nexus."
