"""DSLR FUSION private WSGI image editing gateway.

Deploy behind HTTPS with ONE gunicorn worker (the in-memory rate limiter is per process).
No image or prompt is written to persistent storage by this service.
"""
import base64
import hmac
import io
import json
import math
import os
import threading
import time
import urllib.error
import urllib.request
import uuid
from collections import deque
from email import policy
from email.parser import BytesParser

from PIL import Image

API_URL = "https://api.openai.com/v1/images/edits"
MODEL_DEFAULT = "gpt-image-2.6-sunburst"
BODY_MAX = 20 * 1024 * 1024
IMAGE_MAX = 18 * 1024 * 1024
RESULT_MAX = 40 * 1024 * 1024
PIXELS_MAX = 8_294_400
Image.MAX_IMAGE_PIXELS = 25_000_000
_slots = threading.BoundedSemaphore(1)
_lock = threading.Lock()
_times = deque()

class Problem(Exception):
    def __init__(self, status, message):
        super().__init__(message)
        self.status, self.message = status, message

def native_size(width, height, detail="maximum"):
    """Return valid provider render dimensions, preserving ratio to 16-px rounding."""
    if min(width, height) < 1:
        raise Problem(400, "Invalid image dimensions.")
    ratio = max(width, height) / min(width, height)
    if ratio > 3:
        raise Problem(422, "Source aspect ratio is beyond 1:3 to 3:1. Crop the photo first.")
    limit = 3840 if detail == "maximum" else 2048
    long_edge = int(min(limit, math.sqrt(PIXELS_MAX * ratio)) // 16) * 16
    while long_edge >= 16:
        short_edge = max(16, int(round(long_edge / ratio / 16)) * 16)
        # round up at the 3:1 limit; never exceed the area cap
        short_edge = max(short_edge, int(math.ceil(long_edge / 3 / 16)) * 16)
        if long_edge * short_edge <= PIXELS_MAX:
            break
        long_edge -= 16
    if long_edge * short_edge < 655_360:
        raise Problem(422, "Cannot request valid render dimensions.")
    return (long_edge, short_edge) if width >= height else (short_edge, long_edge)

def multipart(environ):
    ctype = environ.get("CONTENT_TYPE", "")
    if not ctype.lower().startswith("multipart/form-data;"):
        raise Problem(415, "Expected multipart/form-data.")
    try:
        length = int(environ.get("CONTENT_LENGTH") or 0)
    except ValueError:
        raise Problem(400, "Invalid Content-Length.")
    if not 0 < length <= BODY_MAX:
        raise Problem(413, "Upload is empty or exceeds 20 MB.")
    body = environ["wsgi.input"].read(length)
    if len(body) != length:
        raise Problem(400, "Incomplete request.")
    try:
        msg = BytesParser(policy=policy.default).parsebytes(
            b"Content-Type: " + ctype.encode("ascii") + b"\r\nMIME-Version: 1.0\r\n\r\n" + body)
        if not msg.is_multipart() or msg.defects:
            raise ValueError()
        result = {}
        for part in msg.iter_parts():
            name = part.get_param("name", header="content-disposition")
            if name not in {"prompt", "image", "quality", "detail", "mode"} or name in result:
                raise ValueError()
            result[name] = part.get_payload(decode=True)
        return result
    except (ValueError, UnicodeError, TypeError):
        raise Problem(400, "Malformed multipart request.")

def typed_text(fields, name, default="", length=12000):
    try:
        text = fields.get(name, default.encode()).decode("utf-8").strip()
    except (UnicodeError, AttributeError):
        raise Problem(400, "Invalid request text.")
    if len(text) > length:
        raise Problem(400, "Prompt or parameter is too long.")
    return text

def source_dimensions(photo):
    if not photo or len(photo) > IMAGE_MAX or not photo.startswith(b"\xff\xd8\xff"):
        raise Problem(400, "Expected a JPEG photo up to 18 MB.")
    try:
        with Image.open(io.BytesIO(photo)) as im:
            if im.format != "JPEG" or im.width * im.height > 16_000_000:
                raise ValueError()
            width, height = im.size
            im.verify()
            return width, height
    except (OSError, ValueError, Image.DecompressionBombError):
        raise Problem(400, "Invalid photo or too many pixels.")

def encode_request(fields, photo):
    boundary = "Fusion" + uuid.uuid4().hex
    out = io.BytesIO()
    prefix = ("--" + boundary + "\r\n").encode()
    for name, value in fields.items():
        out.write(prefix + f'Content-Disposition: form-data; name="{name}"\r\n\r\n'.encode())
        out.write(str(value).encode("utf-8") + b"\r\n")
    out.write(prefix + b'Content-Disposition: form-data; name="image[]"; filename="photo.jpg"\r\nContent-Type: image/jpeg\r\n\r\n')
    out.write(photo + b"\r\n")
    out.write(("--" + boundary + "--\r\n").encode())
    return "multipart/form-data; boundary=" + boundary, out.getvalue()

def call_provider(photo, prompt, quality, detail, mode, key):
    w, h = source_dimensions(photo)
    rw, rh = native_size(w, h, detail)
    model = os.environ.get("FUSION_IMAGE_MODEL", MODEL_DEFAULT)
    fields = {"model": model, "prompt": prompt, "size": f"{rw}x{rh}",
              "quality": quality, "output_format": "png", "n": "1",
              "complexity": "low" if mode == "master" else "medium"}
    ctype, body = encode_request(fields, photo)
    req = urllib.request.Request(API_URL, body, headers={
        "Authorization": "Bearer " + key, "Content-Type": ctype}, method="POST")
    try:
        with urllib.request.urlopen(req, timeout=540) as response:
            raw = response.read(58 * 1024 * 1024 + 1)
        if len(raw) > 58 * 1024 * 1024:
            raise Problem(502, "AI response exceeded service limit.")
        data = base64.b64decode(json.loads(raw)["data"][0]["b64_json"], validate=True)
        if len(data) > RESULT_MAX or not data.startswith(b"\x89PNG\r\n\x1a\n"):
            raise Problem(502, "Invalid or oversized AI result.")
        with Image.open(io.BytesIO(data)) as im:
            if im.format != "PNG" or max(im.size) > 3840 or im.width * im.height > PIXELS_MAX:
                raise Problem(502, "AI returned unsupported image dimensions.")
            im.verify()
        return data
    except urllib.error.HTTPError as exc:
        code = exc.code
        exc.close()
        messages = {400:"AI provider rejected this request (check model, size and prompt).",
                    401:"AI provider authentication failed; check server API key.",
                    403:"AI provider denied this model or project; check verification and access.",
                    404:"AI model or endpoint unavailable for this project.",
                    429:"AI provider quota or rate limit reached; check API billing and limits."}
        raise Problem(502, messages.get(code, f"AI provider error ({code}). No retry attempted."))
    except (urllib.error.URLError, TimeoutError):
        raise Problem(504, "AI connection failed or timed out. Check service history before retrying.")
    except (ValueError, KeyError, IndexError, TypeError, OSError, Image.DecompressionBombError):
        raise Problem(502, "AI returned an invalid image response.")

def response(start_response, status, body, mime="application/json"):
    if not isinstance(body, bytes):
        body = json.dumps(body).encode("utf-8")
    phrases = {200:"OK",400:"Bad Request",401:"Unauthorized",404:"Not Found",405:"Method Not Allowed",
               413:"Payload Too Large",415:"Unsupported Media Type",422:"Unprocessable Content",
               429:"Too Many Requests",500:"Internal Server Error",502:"Bad Gateway",503:"Service Unavailable",504:"Gateway Timeout"}
    start_response(f"{status} {phrases[status]}", [
        ("Content-Type",mime),("Content-Length",str(len(body))),
        ("Cache-Control","no-store"),("X-Content-Type-Options","nosniff")])
    return [body]

def app(environ, start_response):
    path, method = environ.get("PATH_INFO"), environ.get("REQUEST_METHOD")
    if path == "/healthz" and method == "GET":
        return response(start_response,200,{"status":"ok","version":"6.0"})
    if path != "/edit":
        return response(start_response,404,{"error":"Use POST /edit."})
    if method != "POST":
        return response(start_response,405,{"error":"Method not allowed."})
    token,key = os.environ.get("FUSION_ACCESS_TOKEN",""),os.environ.get("OPENAI_API_KEY","")
    if len(token)<24 or not key:
        return response(start_response,503,{"error":"AI server is not configured."})
    if not hmac.compare_digest(environ.get("HTTP_AUTHORIZATION","").encode(),("Bearer "+token).encode()):
        return response(start_response,401,{"error":"Invalid backend access token."})
    if not _slots.acquire(blocking=False):
        return response(start_response,429,{"error":"One image is already processing. Try again after it finishes."})
    try:
        fields=multipart(environ)
        photo=fields.get("image")
        prompt=typed_text(fields,"prompt")
        quality=typed_text(fields,"quality","xhigh",16)
        detail=typed_text(fields,"detail","maximum",16)
        mode=typed_text(fields,"mode","master",16)
        if not prompt or quality not in {"high","xhigh","max"} or detail not in {"maximum","balanced"} or mode not in {"master","custom"}:
            raise Problem(400,"Invalid or missing edit parameters.")
        source_dimensions(photo)
        with _lock:
            now=time.monotonic()
            while _times and now-_times[0]>=3600:
                _times.popleft()
            cap=max(1,min(100,int(os.environ.get("FUSION_EDITS_PER_HOUR","12"))))
            if len(_times)>=cap:
                raise Problem(429,"Private server hourly request limit reached.")
            _times.append(now)
        result=call_provider(photo,prompt,quality,detail,mode,key)
        return response(start_response,200,result,"image/png")
    except Problem as exc:
        return response(start_response,exc.status,{"error":exc.message})
    except Exception:
        return response(start_response,500,{"error":"Internal server error; check backend configuration."})
    finally:
        _slots.release()
