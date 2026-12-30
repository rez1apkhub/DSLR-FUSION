# V11.0 — Test Report
## Stage-by-stage changes
| Stage | Implemented |
|---|---|
| V8.0 | Adaptive source analysis, three auto styles, prompt composition, custom input relocated near one-click action |
| V9.0 | Bundled on-device ML Kit person segmentation integration, mask-aligned selective light/bokeh, foreground-excluding weighted blur, independent HSL, movable crops, local automatic tone |
| V10.0 | Crop-aware source decode, estimated heap budget in both export paths, native PNG, 2K fallback, high-resolution original-file rendering |
| V11.0 | Shared layered glass UI, two mode home screen, visible photo analysis, final workflow, original branding preserved |

## Executed tests
- 5 PixelEngine, 13 preview/consent, 26 original Offline Pro, and 33 AdvancedPhoto assertions (77 total). New tests verify adaptive analysis/prompt, exact master prefix, distinct styles, crop position, independent HSL bands, mask sample/confidence, background color exclusion, selective relight, foreground blur protection and memory budget.
- 6 mocked Python API gateway tests. No live AI invocation or payment.
- All 19 Android Java files parsed with Java 17 syntax parser (not Android API type checking).
- XML/YAML, archive integrity, version, original logo/launcher icon, Master Prompt and backend source equality checked.

## Private reference comparison — preflight analysis only
Downsampled pixel readings from the two user-provided reference images were used only for this test; neither picture nor its pixel data is distributed in this repository. The source and edited reference were each 1152 × 1536 in the supplied copies. Values are approximate normalized 0–1 statistics, not a quality or identity score. The simpler test sample used nearest sampled pixels; actual Android preview sampling may differ slightly.

| Metric | Source photo | Edited reference |
|---|---:|---:|
| Bright pixels (luma >= 248) | 9.8% | 1.5% |
| Center-region mean luma | 0.432 | 0.462 |
| Outer-region mean luma | 0.605 | 0.570 |
| Mean RGB channel spread | 0.147 | 0.219 |

Source classification: balanced global exposure, backlit center, clipped highlights. Reference classification: balanced global exposure, backlit center. The new auto prompt adapts to detected clipping and backlighting. This is evidence of analysis behavior, NOT evidence that the app has recreated the edited image, or that it will achieve identical quality.

## Device acceptance checklist
1. GitHub build: install APK from CI, confirm launch and both modes, developer credit and original icon. Test previous version update if same signing key.
2. Online: configure HTTPS gateway and active API billing. Import original photo; ensure no upload before explicit tap. Review master/adaptive prompt. Tap Enhance Photo, authorize the cloud request; verify real result or clear error. Do not automatically retry a paid operation. Compare both children's expressions, face shape, skin tone, pose, clothing, background, lighting, blur transitions and texture against the reference. Check no new objects, text or halos. Save native PNG and 4K JPG, inspect pixels. Check custom mode and consent revocation.
3. Offline: turn on airplane mode and choose a local portrait. Test Auto tone, all tool groups, independent HSL edits, crop position, history, presets. In DSLR focus tap Detect people and check output and status; test two-person portrait and failure/fallback scene. Check hair, hands, clothing/background edges, rotate/flip/crop/perspective alignment, selective relight; review and export 4K. No Internet is needed for model inference, provided the bundled dependency is resolved into the APK.
4. 4GB phone: test large square and portrait sources plus 4K/2K export JPG/PNG/WebP, picker cancellation, rotate portrait/landscape, Back, and leave/reopen. Record processing time, memory failures, UI scrolling and compare accuracy. Native PNG must retain provider bytes.
5. Run on at least one other compatible phone before public release. Check no EXIF or identity guarantees beyond actual results.

## Not validated
Actual Android build/dependency resolution, real segmentation model invocation, accuracy or mask alignment on device, runtime memory/render speed, actual AI API account access or resulting photographic quality, Android package signature compatibility, and subjective UI appearance. Mocked and pure tests are not proof of DSLR-like output. Model-dependent image editing may alter identity; user review is required.
