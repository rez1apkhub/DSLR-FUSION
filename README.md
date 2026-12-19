# DSLR FUSION — V5.0 Android Edition
Developed by Rez1

## GitHub APK build
This is a **new Native Android project**, not a web update. Use a separate repo e.g. DSLR-FUSION-ANDROID to avoid old Pages workflows. Extract ZIP, upload all contents including hidden `.github/workflows/android.yml` into repo root. From Actions choose Build DSLR FUSION Android APK, run workflow, then download DSLR-FUSION-V5.0-APK artifact, unzip and install app-debug.apk. On Android permit install from this source only if you trust your build. The output is a debug APK signed by the runner; it is not a store release. A dedicated release key is needed later for reliable version upgrades.

## Features
- Native Android 9+ Java application; approved icon, multicolor raised glass-like cards, glowing green credit.
- Exact user-supplied master prompt stored as an offline asset. One-click geometry-preserving, conservative tonal/color adjustment and edge-aware smoothing approximates its intent; it does NOT run a generative model, detect faces, recreate lenses, or guarantee identity/noise-free quality.
- Original-vs-result preview; reset; adjustable local enhancement and noise reduction; skin-color heuristic. No geometry reshaping, facial reconstruction, cloud/API call, or upload in Offline mode.
- 4K output is defined as 3840 pixels on the long edge; 16:9 landscape is 3840x2160. JPG/PNG/WebP, original or center crop, no added watermark. Resampling is conventional, not AI super-resolution. Offline export reprocesses source at export resolution.
- Row-based processing and bounded preview size to reduce memory use, tested on synthetic colors only. 4GB RAM is the design goal, not a device support guarantee; device testing needed. Crop export may allocate two large bitmaps.
- Custom prompt online tab sends selected image + prompt to trusted HTTPS endpoint ONLY after consent. Requires server and access token. Optional sample backend provided separately; not hosted. Online service may incur charges and may alter faces. Review every result.
- No storage permission required; uses system photo picker and save dialog. Internet permission is only used for explicit online mode. Imported URI and session token are not persisted.
- V4.0 web UI replaced; V5 foundation does not include every old manual filter, lens blur, detailed color controls, or undo history. Planned next versions.
## Build locally
Requires JDK 17, Gradle 8.9, Android SDK platform 35 + build tools 34.0.0. Run `bash tests/run.sh` then `gradle :app:assembleDebug`. Source bundle does not contain APK, SDK, or Gradle binary.
