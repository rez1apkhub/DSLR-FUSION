# Optional online custom prompt backend
This is server code, NOT part of the APK. Offline mode requires none of it.
Use a trusted, privately administered HTTPS server. Install dependencies with pip.
Set environment variables OPENAI_API_KEY and FUSION_ACCESS_TOKEN (a strong random secret).
Optional FUSION_IMAGE_MODEL selects an available image edit model. The default uses the documented image edits endpoint with gpt-image-2.6-flare; verify availability for your account.
Run `gunicorn --bind 127.0.0.1:8000 --timeout 300 server:app` behind an HTTPS reverse proxy, configure request limits and rate limiting. Never put provider secrets into GitHub, the APK, or client logs. Enter the public HTTPS endpoint ending with /edit and the access token in the APK. Treat the token as a secret. The app doesn't store the token persistently. Photographs and prompt are forwarded to the image provider on confirmation. Review provider privacy and cost before use. This backend is an example, not deployed, security-audited, or live-tested.
