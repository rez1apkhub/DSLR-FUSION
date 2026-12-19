# DSLR FUSION V6.0 — private AI image-editing server

This is the real generative AI path. It accepts a photograph and prompt, sends them to OpenAI's Image Edits API, and returns the resulting PNG. It does not simulate editing using color filters.

## One-time setup
1. Create/verify an OpenAI API project at https://platform.openai.com/ and configure API billing and usage limits. An existing ChatGPT Plus subscription is separate. Confirm that your project has access to the selected model.
2. Create a project API key. **Never upload this key to GitHub or put it in the APK.**
3. Generate a separate private backend token: e.g. `python -c "import secrets; print(secrets.token_urlsafe(32))"`. Keep it private.
4. Deploy this directory as a private single-instance HTTPS Docker web service. Example using Render: connect this GitHub repository, create a Web Service, select Docker, specify root directory `online-backend`, Dockerfile `./Dockerfile`, and health check `/healthz`. Choose hosting with enough memory (prefer at least 1 GB) and request timeouts of 10 minutes or more. Hosting may cost money; do not select a paid plan unless you accept its price.
5. Set the following **server-side environment variables** in the host's settings. Do not commit a real .env file.

| Variable | Value |
|---|---|
| OPENAI_API_KEY | Your private project API key |
| FUSION_ACCESS_TOKEN | Your own long random access token (at least 24 characters) |
| FUSION_IMAGE_MODEL | Optional; default gpt-image-2.6-sunburst |
| FUSION_EDITS_PER_HOUR | Optional; default 12; per-process private service rate limit |

6. Deploy; open `https://YOUR-SERVICE-HOST/healthz` in a browser and ensure it returns version 6.0. This does NOT check provider credentials or billing.
7. In DSLR FUSION, open AI server settings. Enter `https://YOUR-SERVICE-HOST/edit` and the separate FUSION_ACCESS_TOKEN. Optionally remember it securely on the device. Do not enter the OpenAI API key. Save settings, import a photo, choose Master AI and tap Generate.

For local testing (not a public internet deployment):
```sh
python -m pip install -r requirements.txt
python -m unittest -v test_server.py
# export the secrets in a secure shell/environment, then:
gunicorn --bind 127.0.0.1:8000 --workers 1 --threads 4 --timeout 650 server:app
```
Production requires trusted HTTPS termination. Configure appropriate host request-size and timeout settings. The APK will not accept plain HTTP.

## Privacy and quality
The server performs an authenticated single edit after explicit confirmation in the APK. Source image and prompt are sent to the backend and OpenAI; the service code does not persist them, but the provider and hosting platform have their own data policies. No automatic retries. Provider errors are surfaced without echoing upstream request contents or secrets. The access token and per-process limit are intended for private/personal use, not a public multi-user service. Use one worker/instance, keep requests private, rotate keys/tokens, and set provider budgets and rate limits. Use stronger per-user authentication, durable usage accounting and abuse controls before a public release.

The server uses the original aspect ratio within provider constraints, chooses valid native resolutions rounded to 16 px (up to 8,294,400 pixels) and requests high/xhigh/max quality. 16:9 maximum detail requests 3840x2160, portrait 9:16 requests 2160x3840. A square maximum is 2880x2880; 3840x3840 exceeds the provider's pixel ceiling. Actual output dimensions are shown on-device. The 4K export option may resample the output; native PNG export copies the original AI result exactly. Generative models can alter faces and introduce artifacts; verify the original/edited comparison. No quality or face-identity guarantee.

Current API docs: https://developers.openai.com/api/docs/guides/image-generation
Key safety: https://help.openai.com/en/articles/5112595-best-practices-for-api-key-safety
Docker deployment example: https://render.com/docs/docker
