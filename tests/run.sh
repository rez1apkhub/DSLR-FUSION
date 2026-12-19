#!/usr/bin/env bash
set -euo pipefail
d=$(mktemp -d); trap 'rm -rf "$d"' EXIT
javac -d "$d" app/src/main/java/com/rez1/dslrfusion/PixelEngine.java tests/PixelEngineTest.java
java -cp "$d" PixelEngineTest
