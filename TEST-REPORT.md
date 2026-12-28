# DSLR FUSION V7.0 — Verification
## Executed
- 5 PixelEngine assertions passed.
- 13 PreviewMath and ConsentPolicy assertions passed.
- 26 Offline Pro assertions passed (neutral pixels, recipe copy, presets, undo/redo, exposure, monochrome, curves, HSL range, focus mask, geometry/4K crop, preview mapping, blur and noise reduction).
- All 13 Android Java sources passed Java 17 parser syntax checks. This does NOT perform Android API type checking or build an APK.
- All 6 mocked Python gateway tests passed. No provider request or payment was made.
- Manifest/style XML, workflow YAML, original prompt/icon/gateway byte equality and ZIP structure checked.

## Device acceptance checklist
1. GitHub Actions build succeeds. Download and install APK on Nubia A76 and another Android 9+ device if available. Verify app launches, branding and both studio cards are accessible.
2. With airplane mode on, import a local portrait. Test every tool group, slider, Undo, Redo, Reset, each crop, 90-degree rotation, both flips, preset changes, and focus tap. Compare original vs edited. Export 4K JPG, PNG and WEBP; check dimensions and reopen in gallery.
3. Use a large square and portrait photo, check memory and export time; retry 2K if memory is insufficient. Rotate phone in preview, verify controls are accessible, and press Back. Cancel file picker once, retry, confirm result retained.
4. In Online AI Studio, configure working HTTPS backend and explicitly approve a paid cloud test. Verify importing alone sends no upload. Tap Master AI One Click Edit; ensure genuine result appears or actionable error. Compare identity, framing, expression, skin tone and details. Save native PNG and 4K JPG. Test Custom AI separately. Revoke consent and check next upload asks again. Do not repeatedly make paid test calls.
5. Verify no watermark and correct credit in app corner. Check saved output at full resolution (on-device preview is smaller). Confirm output quality on both high-quality and noisy original inputs.

## Not validated here
Android SDK/Gradle compilation, touch/UI on physical phone, real memory use and speed, provider account access/live requests, server deployment, and subjective/identity comparison of generated photos. Mock tests are not image-quality measurements. Offline focus blur is radial, skin protection is heuristic, and low-resolution sources require upscaling. Gemini API is not included.
