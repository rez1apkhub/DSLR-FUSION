# V6.1 verification
- PixelEngine: 5 existing Java assertions passed.
- PreviewMath and ConsentPolicy: 13 new Java assertions passed (fit with aspect preserved, zoom/pan bounds, slider clamp, default deny, server/token scope, empty token, non-plaintext fingerprint).
- Python backend: 6 existing automated mocked gateway tests passed; protocol unchanged.
- All 6 Java sources parsed under Java 17 syntax. Android API type checking was unavailable.
- Manifest/style XML and GitHub workflow YAML parsed successfully.
- Master Prompt and both official icon files byte-identical to V6.0.
- V6.1 artifact name and Android version updated, original SDK installation correction retained.
- No compiled APK, emulator, actual device gesture/runtime test, live API credentials, backend deployment, or genuine generated-photo QA run in this environment.

Manual acceptance checklist (after GitHub build):
1. Import photo in Offline mode, tap One Click Edit, confirm preview opens automatically.
2. Switch Edited/Original/Compare; drag divider and slider; pinch, double tap and pan in single-photo mode.
3. Save 4K, cancel file picker once and repeat; confirm preview returns and saved photograph is 3840px on long edge.
4. Rotate preview and verify landscape controls and back button.
5. With configured cloud server, import a photo; verify no upload yet. First edit asks for approval; cancel and retry. Opt in to one-click and confirm. Future tap for same backend/token must start directly; changing token/server or revoking should ask again. Avoid unwanted paid test calls.
6. Cloud success automatically opens preview, compare identity and native resolution, then save native PNG. Cloud error must show a truthful error and must not fake an edited photo.
