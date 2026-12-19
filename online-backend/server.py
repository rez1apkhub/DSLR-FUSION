"""Optional HTTPS backend. Deploy behind a TLS reverse proxy; no API key in APK."""
import base64
import hmac
import os
import requests
from flask import Flask, Response, request

app = Flask(__name__)
app.config["MAX_CONTENT_LENGTH"] = 12 * 1024 * 1024

@app.post("/edit")
def edit():
    token = os.environ.get("FUSION_ACCESS_TOKEN", "")
    key = os.environ.get("OPENAI_API_KEY", "")
    if not token or not key:
        return {"error": "Service not configured"}, 503
    if not hmac.compare_digest(request.headers.get("Authorization", ""), "Bearer " + token):
        return {"error": "Unauthorized"}, 401
    prompt = request.form.get("prompt", "").strip()
    image = request.files.get("image")
    if not prompt or len(prompt) > 12000 or not image:
        return {"error": "Provide an image and prompt"}, 400
    photo = image.read(10 * 1024 * 1024 + 1)
    if len(photo) > 10 * 1024 * 1024 or not photo.startswith(b"\xff\xd8\xff"):
        return {"error": "Expected JPEG up to 10 MB"}, 400
    try:
        result = requests.post(
            "https://api.openai.com/v1/images/edits",
            headers={"Authorization": "Bearer " + key},
            files={"image[]": ("photo.jpg", photo, "image/jpeg")},
            data={"model": os.environ.get("FUSION_IMAGE_MODEL", "gpt-image-2.6-flare"),
                  "prompt": prompt, "output_format": "png"},
            timeout=(20, 260),
        )
        if not result.ok:
            return {"error": "Upstream editing failed"}, 502
        data = base64.b64decode(result.json()["data"][0]["b64_json"], validate=True)
        if not data.startswith(b"\x89PNG\r\n\x1a\n") or len(data) > 30 * 1024 * 1024:
            return {"error": "Invalid or oversized vendor image"}, 502
        return Response(data, mimetype="image/png", headers={"Cache-Control": "no-store"})
    except (requests.RequestException, ValueError, KeyError, IndexError, TypeError):
        return {"error": "Image editing service unavailable"}, 502
