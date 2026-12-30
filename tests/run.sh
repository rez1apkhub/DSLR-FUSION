#!/usr/bin/env bash
set -euo pipefail
d=$(mktemp -d); trap 'rm -rf "$d"' EXIT
javac -d "$d" app/src/main/java/com/rez1/dslrfusion/{PixelEngine,PreviewMath,ConsentPolicy,ProSettings,ProGeometry,ProEngine,EditHistory,PhotoAnalysis,PersonMask,ExportPlan}.java tests/{PixelEngineTest,PreviewConsentTest,OfflineProTest,AdvancedPhotoTest}.java
java -cp "$d" PixelEngineTest
java -cp "$d" PreviewConsentTest
java -cp "$d" OfflineProTest
java -cp "$d" AdvancedPhotoTest
