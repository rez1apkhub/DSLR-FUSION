#!/usr/bin/env bash
set -euo pipefail
d=$(mktemp -d); trap 'rm -rf "$d"' EXIT
javac -d "$d" app/src/main/java/com/rez1/dslrfusion/{PixelEngine,PreviewMath,ConsentPolicy,ProSettings,ProGeometry,ProEngine,EditHistory}.java tests/{PixelEngineTest,PreviewConsentTest,OfflineProTest}.java
java -cp "$d" PixelEngineTest
java -cp "$d" PreviewConsentTest
java -cp "$d" OfflineProTest
