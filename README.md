# DSLR FUSION V6.1 — One Click AI & Photo Preview
Developed by Rez1

## V6.1 upgrade
1. Import a photograph. Master AI is selected by default. The prominent **ONE CLICK EDIT** button is beside the photo import action, before advanced settings.
2. Tap One Click Edit. Offline mode edits immediately. Cloud mode requires a configured V6 backend and internet. On first use, review the upload/paid API warning. Explicitly check the option to allow future one-click edits for the same server and token, if desired. Only a user's Edit button tap starts an upload; importing a photo never uploads it. The saved consent is scoped to the chosen server and token and can be revoked in AI Server Settings.
3. Follow actual processing stages (preparation, upload, AI editing, response, preview). No fabricated percentage. The button is disabled while processing.
4. On a successful edit, the app automatically opens a dedicated full-screen **Photo Preview** for both cloud and offline results.
5. Edited and Original buttons display each photo separately. Compare offers a draggable wipe/accessible slider (original left, edited right). Images independently fit the screen; framing may differ if AI modifies the aspect or composition. In single-photo mode, pinch or double-tap to zoom; drag while zoomed to pan. The preview is bounded to 1280 pixels for phone memory performance, not a 1:1 inspection of native 4K pixels.
6. Download 4K saves a high-quality JPG using the result's original aspect ratio (3840 px long edge), resampling if needed. For cloud edits, Save native AI PNG preserves the returned image bytes. The system save dialog still asks for a file destination. After saving or canceling, return to the result preview. Close preview to configure other ratios/PNG/WebP in the editor. Tap the result thumbnail or Open result preview to reopen without paying for a new edit.

## GitHub APK build
Extract this ZIP and replace all project files at repository root, including hidden .github/workflows/android.yml. Commit to main, then Actions → Build DSLR FUSION Android APK. Download DSLR-FUSION-V6.1-APK after the build succeeds. This is a source package, not a compiled APK. A debug APK signed by a different runner may require uninstalling the prior app; save photos first. Uninstalling removes server configuration and consent.

## Cloud backend
The existing V6.0 backend protocol is **unchanged**. If your V6.0 backend is deployed and operational, no redeployment is required. On a fresh setup see online-backend/README.md. A private HTTPS backend and active OpenAI API project/billing/model access are still required for Master AI and Custom AI; native Android UI does not make cloud generation free or permit offline prompt editing. No OpenAI API key goes in the APK. API processing may alter faces; use Original/Compare before saving. No automatic retries.

Offline remains basic local color/noise enhancement; no generative AI. Original master prompt and approved icon are unchanged. Same application ID and encrypted backend token storage, versionCode 61.

## Validation
See TEST-REPORT.md. Local JVM tests and equivalent source syntax parsing, backend mocked test suite, XML/YAML and ZIP validation were run. No Android SDK/emulator or live generative service was available in this workspace; actual compilation, touch interaction and Nubia A76 device memory/runtime testing require GitHub/device verification.
