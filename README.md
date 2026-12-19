# DSLR FUSION V6.0 — Generative AI Android Edition
Developed by Rez1

## Main change from V5.0
The default Master AI mode and separate Custom AI mode actually request generative AI image edits through a private HTTPS server. The exact original master prompt is included in assets; master mode appends explicit scene/face/skin/no-grain/no-watermark safeguards. Online operation requires a configured server, a paid API project with model access, internet, and confirmation before each image upload. No API key is embedded in the APK. Local basic enhancement remains an optional offline mode (not generative AI).

## APK build (GitHub)
Extract this ZIP and replace files at the root of the existing Android repository, including hidden `.github/workflows/android.yml`. Do not use the old Pages workflow. Commit to main, open Actions → Build DSLR FUSION Android APK. The workflow includes the Android SDK setup correction, local-engine tests, and a separate mocked backend test job. Download the artifact DSLR-FUSION-V6.0-APK after the build job succeeds; extract and install app-debug.apk. An APK built on a different GitHub runner may have a different debug signing key, so Android may require uninstalling V5 first (which deletes app data); save photos outside the app before uninstalling. Production signing is a separate task.

Locally: JDK 17, Gradle 8.9, Android SDK platform 35 and tools 34.0.0; run `bash tests/run.sh` and `gradle :app:assembleDebug`. This ZIP has no compiled APK or SDK.

## Activate real AI editing
Read `online-backend/README.md`. It includes one-time deployment and setup instructions for a private Docker/HTTPS host and OpenAI API project.

Once configured, the workflow is:
1. Import original photo.
2. Choose Master AI (preloaded prompt; default) or Custom AI; optionally select render quality/size.
3. Tap Generate, confirm cloud upload/charge, and wait for the real AI response.
4. Compare original and result. Save the native AI PNG (original bytes) or download 4K long-edge JPEG/PNG/WebP. Optional center crops for social and wallpapers. No added watermark.

The selected model defaults to gpt-image-2.6-sunburst, highest-detail native render size, xhigh quality; choose high or balanced size to reduce usage. Model eligibility and pricing depend on the API project. Native width/height obey the API's total-pixel limit. 4K export is high-quality resampling if native long edge is smaller. Face preservation and grain removal are prompted priorities, not guaranteed.

Approved app icon and multicolor raised glass-style UI retained; signature is small glowing green. On-device upload image preparation uses disk streaming, controlled 1280-pixel previews, and separate full-resolution export to reduce memory pressure on phones such as Nubia A76. 4GB RAM compatibility remains unverified. Keep the app open during cloud requests. Original photo is never overwritten. The private backend token may be encrypted via Android Keystore and remembered on the phone; OpenAI API key stays server-side. Never commit credentials.

## Test status
See TEST-REPORT.md. Android SDK/emulator and a paid live AI endpoint were not available in the development environment. Syntax and local algorithm assertions plus mocked gateway tests are not an actual compiled-device or live output-quality test.
