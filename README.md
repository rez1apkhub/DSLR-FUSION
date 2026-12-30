# DSLR FUSION V11.0 — DSLR Quality / Dual Studio
Developed by Md. Rezwanul Islam

**Full cumulative repository:** V8 Auto AI Enhancement + V9 Manual Pro + V10 4K optimization + V11 Glass UI. Deploy this one ZIP only. Android 9+; application ID com.rez1.dslrfusion, versionCode 110. The approved original launcher/brand icon and original user Master Prompt are retained byte-for-byte.

## AUTO AI ENHANCEMENT (online)
1. Open Auto AI Enhancement and import a photo.
2. The app calculates small-sample luminance percentiles, clipping, shadows, center-versus-outer lighting, color intensity and fine variation on the device. It displays a concise result and builds adaptive editing instructions. These metrics are not face recognition or a measurement of native detail.
3. Professional DSLR is the default style. Natural (gentle) and Cinematic (stronger) are selectable. The original Master Prompt is added verbatim, followed by identity, expression, scene, depth-aware blur, highlight/shadow, natural texture and color constraints. Guidance adapts to the photo. Custom AI mode accepts your own prompt.
4. Set up the existing private HTTPS gateway once. Only an explicit Enhance Photo tap and applicable consent start an upload. The actual cloud model receives the photo and prompt; there is no simulated AI output and no automatic paid retry. Extra high quality is default; High and Maximum (potentially higher cost) are options.
5. On success, the app opens Photo Preview automatically. Compare, Original, Edited, zoom/pan, native AI PNG and 4K download. Review each person's identity and details before saving. Choose alternate crop, resolution (4K / native / 2K) and JPG, PNG, WebP in the editor.

The current gateway calls the OpenAI Image Edits API using GPT-Image-2.6 Sunburst by default. Its protocol and backend code are unchanged from V7. A working existing deployment can be reused. For a fresh one, see online-backend/README.md. Internet, private HTTPS endpoint, backend token and an active provider account/API billing are required. ChatGPT Plus alone is not an API subscription. Gemini is not integrated. Native render limits depend on aspect ratio and model. There is no guarantee of exact identity, recovered missing detail, or matching ChatGPT consumer-app results; live quality acceptance is required.

## MANUAL PRO EDITOR (offline)
Import a locally available image. On-device processing does not send photos to the editing gateway.
- **Auto tone:** Local adaptive starting point; applies bounded exposure, shadow, highlight, contrast, vibrance, noise and detail settings based on the source. It is not generative AI. Adjust its results manually. Retains framing and other settings unless specifically recomputed.
- **Light:** Exposure, brightness, contrast, highlights, shadows, HDR-style tonal mapping, whites, blacks, dehaze-like contrast.
- **Color / HSL:** Independent retained HSL bands (all, red, orange, yellow, green, cyan, blue, purple), saturation, vibrance, warmth, tint.
- **RGB curves:** Three adjustable points for master and R/G/B.
- **Detail:** Edge-aware noise reduction, restrained sharpening, clarity and skin-color heuristic protection. No face reshaping.
- **DSLR focus:** Tap **Detect people** to generate a real confidence matte using the bundled on-device Google ML Kit selfie segmentation model; no cloud photo processing and no separate model download expected. Detect works on single/multiple people where the model is confident. Use bokeh, edge softness, subject relighting and background exposure; the low-resolution matte is transformed with crop, flip, rotation and perspective. Weighted background blur avoids including confident foreground pixels in the blur color estimate. Check hair, clothing and hands for edge mistakes. Radial focus remains available for other scenes or detector failure. Detection is initiated explicitly, not per slider. ML Kit is a beta SDK; actual inference and package compatibility must be device-tested. SDK telemetry may be subject to its own policies (photo processing is on-device).
- **Effects:** Cinematic split tone, vignette, film fade and mono.
- **Geometry:** Photo, social and phone ratios, movable crop, rotate, flip and perspective.
- Presets, reset, non-destructive bounded undo/redo, debounced live preview, full-screen before/after and export. Edits are session-based; save before leaving.

## V10 output / memory
4K = 3840 px long edge, aspect preserved unless a crop is selected. For example landscape 16:9 3840 × 2160, portrait 4:5 3072 × 3840. Native PNG copies the original AI response without re-encoding when no crop is selected. Offline reopens the source file and renders with the exact recipe and source mask, not from the thumbnail. Both export paths choose a source decode size based on crop and estimated Android heap budget; maximum offline input edge is 6000, and AI upload is capped at 3840 and 18 MB. Low-heap phones may use a smaller input and then resample; export indicates resampling. JPEG quality 100, lossless PNG, lossless WebP on Android 11+ (legacy maximum-quality WebP otherwise). 2K fallback. Originals unchanged and no watermark. Pixel dimensions alone do not guarantee native 4K texture or noise-free output. No neural super-resolution or guaranteed noise removal.

## V11 visual design & workflow
New two-mode home screen, consistent multilayer glass gradients, colored rims, glow, touch feedback, and green developer credit. Separate online auto/custom workflow and compact manual editor; portrait/landscape preview layout. Existing approved artwork is unchanged.

## Deploy only once
1. Extract the full ZIP and upload the project files at the existing repository root (not inside a parent folder). Replace matching files. Include hidden `.github/workflows/android.yml`.
2. Commit to main. GitHub Actions → Build DSLR FUSION Android APK. The workflow installs the SDK before Gradle, runs JVM assertions, and builds the debug APK. Google Maven dependency is declared for the bundled ML Kit model; CI needs internet to resolve it.
3. Download artifact **DSLR-FUSION-V11.0-APK** once the build succeeds. Install on Nubia A76. In-place update requires the same Android signing key as the installed build. If Android reports signature mismatch, back up photos/settings before uninstalling.
4. If you already deployed the V6 gateway, retain the endpoint/token and existing backend. If not, follow online-backend/README.md. Do not publish API keys or tokens.
5. Test using the original from the benchmark comparison. See TEST-REPORT.md for acceptance checklist.

No APK was compiled in this workspace; no Android SDK, live API credentials, or physical device were available. The application source, Gradle config and CI are provided for a single final deployment. See verification report before treating this as production-ready.

## Vendor documentation
- OpenAI image model: https://developers.openai.com/api/docs/models/gpt-image-2.6-sunburst
- Image generation/editing: https://developers.openai.com/api/docs/guides/image-generation
- Bundled ML Kit selfie segmentation: https://developers.google.com/ml-kit/vision/selfie-segmentation/android
