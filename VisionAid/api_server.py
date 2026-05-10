import base64
import cv2
import numpy as np
from fastapi import FastAPI, Body, HTTPException, UploadFile, File
from fastapi.middleware.cors import CORSMiddleware
import uvicorn

import detector

app = FastAPI()

# Allow all origins for local dev
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

@app.get("/health")
def health():
    return {"status": "ok", "model": "yolov8n"}

# ── Base64 endpoint (used by Spring Boot /api/detect/base64) ──────────────────
@app.post("/detect/base64")
def detect_base64(payload: dict = Body(...)):
    if "image" not in payload:
        raise HTTPException(status_code=400, detail="Missing image field")

    image_data = payload["image"]
    print(f"[DETECT-B64] Request received, image length: {len(image_data)}")

    if "," in image_data:
        image_data = image_data.split(",")[1]

    try:
        img_bytes = base64.b64decode(image_data)
        np_arr = np.frombuffer(img_bytes, np.uint8)
        frame = cv2.imdecode(np_arr, cv2.IMREAD_COLOR)

        if frame is None:
            raise ValueError("Failed to decode image")

    except Exception as e:
        raise HTTPException(status_code=400, detail=f"Image decoding failed: {str(e)}")

    detections = detector.detect(frame)
    print(f"[DETECT-B64] Raw detections: {detections}")

    top_alert = "All clear"
    if detections:
        top_alert = detections[0]["spoken_text"]

    print(f"[DETECT-B64] Top alert: {top_alert}")

    return {
        "success": True,
        "top_alert": top_alert,
        "topAlert": top_alert,          # Flutter camelCase alias
        "topPriorityAlert": top_alert,  # Spring Boot alias
        "low_light": False,
        "lowLight": False,
        "brightness": 120.0,
        "detections": detections
    }

# ── Multipart endpoint (used by Spring Boot /api/detect) ─────────────────────
@app.post("/detect")
async def detect_multipart(image: UploadFile = File(...)):
    print(f"[DETECT-MP] Multipart request received, filename: {image.filename}")
    contents = await image.read()
    np_arr = np.frombuffer(contents, np.uint8)
    frame = cv2.imdecode(np_arr, cv2.IMREAD_COLOR)

    if frame is None:
        raise HTTPException(status_code=400, detail="Failed to decode image")

    detections = detector.detect(frame)
    print(f"[DETECT-MP] Raw detections: {detections}")

    top_alert = "All clear"
    if detections:
        top_alert = detections[0]["spoken_text"]

    print(f"[DETECT-MP] Top alert: {top_alert}")

    return {
        "success": True,
        "top_alert": top_alert,
        "topAlert": top_alert,
        "topPriorityAlert": top_alert,
        "low_light": False,
        "lowLight": False,
        "brightness": 120.0,
        "fps": 0.0,
        "frame_skipped": False,
        "detections": detections
    }

if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=8000)
