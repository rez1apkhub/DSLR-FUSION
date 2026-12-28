# DSLR FUSION V7.0 — Dual Studio Pro
Developed by Md. Rezwanul Islam

Native Android photo editor (Android 9+, arm-independent Java). A new home screen separates two independent studios. Original application ID, icon, Master Prompt and private AI gateway protocol retained.

## 1. Online AI Studio
- Import a photograph, choose Master AI (preloaded, verbatim identity-preserving cinematic portrait prompt) or Custom AI (your own prompt), and tap ONE CLICK EDIT.
- On first use, configure your private HTTPS gateway and explicitly authorize sending the photo and prompt. Optional saved one-tap consent is scoped to the server and token and can be revoked. Import alone never uploads.
- The backend submits genuine image-editing requests to OpenAI's GPT-Image-2.6 Sunburst by default; no filter is passed off as AI, no automatic retry, and provider errors are displayed. Default extra-high quality; High and Maximum are selectable. The model, provider availability and API entitlement determine actual output.
- On success, full-screen Photo Preview opens automatically: Edited, Original, Compare (split slider), pinch/double tap to zoom and pan. Reopen without generating again.
- 4K long-edge export (3840 pixels), native AI PNG option, JPG/PNG/WEBP, social media and phone-wallpaper crop ratios. Native image may be smaller than 4K depending on aspect ratio/provider limits; resampling does not recover missing photographic detail.
- This mode requires internet, a working private backend and an active OpenAI API project. API/hosting costs may apply independently of ChatGPT Plus. Gemini is not integrated in V7.0. AI may alter identity or details despite the prompt; inspect before downloading.

## 2. Offline Pro Studio
No server, account, internet connection or cloud AI needed. Choose a locally available photo and adjust it in seven tool groups:
- Light: exposure, brightness, contrast, highlights, shadows, HDR-style tone, whites, blacks.
- Color / HSL: saturation, vibrance, warmth, tint, hue, saturation and luminance for a selected range (one HSL range at a time).
- Tone curves: master, red, green and blue three-point curves.
- Detail / Portrait: edge-aware noise reduction, sharpness, clarity, skin-color protection heuristic.
- DSLR Focus: manually position the focus by tapping the preview or using sliders; adjust simulated bokeh, radius and edge softness. Radial blur, not semantic subject segmentation.
- Effects: cinematic split tone, vignette, film fade, black-and-white blend.
- Crop / Geometry: centered crop presets, 90-degree rotation, horizontal/vertical flip and perspective sliders.

Ten photography presets (including Original), non-destructive edit recipes, bounded undo/redo, reset, debounced live preview and full-screen before/after comparison.
Review Result → Download 4K JPG or Export Photo → choose 4K, 2K or source-crop size (capped at 3840), JPG (quality 100), PNG, WEBP. The original file is reopened for final rendering, not the low-resolution preview. On low-heap phones the input decoder may reduce size to prevent excessive memory pressure; output remains the requested long-edge resolution. No watermark. Editing does not overwrite the original photo. Edits are session-based; save before leaving the studio. The current engine does not provide generative editing, neural super-resolution, precise AI foreground masks, or DSLR camera hardware emulation. Very noisy or low-resolution inputs cannot be guaranteed to become perfectly noise-free or recover fine detail.

## GitHub APK build
Extract this ZIP and replace the project files at repository root, including hidden .github/workflows/android.yml. Commit to main, then Actions → Build DSLR FUSION Android APK. Download **DSLR-FUSION-V7.0-APK** after the build succeeds. This is a source package; an APK has not been compiled in this workspace. Existing applicationId com.rez1.dslrfusion; versionCode 70. An APK signed by a different debug key may require uninstalling the existing app (save photos and backend settings first).

## Cloud backend
Existing V6.0 backend protocol is unchanged. If your current backend is deployed and working, no redeployment is required. For a fresh setup, read online-backend/README.md. Keep the API key server-side, never in an APK or public GitHub repo. For personal use, configure a private access token, usage budgets and limits. The provider model and supported quality/size options are documented at:
- https://developers.openai.com/api/docs/models/gpt-image-2.6-sunburst
- https://developers.openai.com/api/docs/guides/image-generation

## Validation
See TEST-REPORT.md. Pure Java tests, Android Java syntax parsing, mocked gateway tests, project configuration and archive checks have been run. No SDK, emulator, live provider credentials or Nubia A76 device were available here. Real Android compilation, UI checks, performance and AI photo result quality still require verification.
