import cv2
import numpy as np
import base64
import json
import time
from http.server import BaseHTTPRequestHandler, HTTPServer
from ultralytics import YOLO

print("Loading YOLO model...")
model = YOLO("yolov8n.pt")
print("YOLO loaded successfully!")

KNOWN_WIDTHS = {
    # Existing
    "person": 0.5,
    "car": 1.8,
    "bottle": 0.08,
    "chair": 0.5,
    "door": 0.9,
    "bicycle": 0.6,
    "motorcycle": 0.8,
    "bus": 2.4,
    "truck": 2.4,
    "dog": 0.3,
    "cat": 0.25,
    "cup": 0.08,
    "laptop": 0.35,
    "phone": 0.07,
    "book": 0.2,

    # Road & Outdoor
    "traffic light": 0.3,
    "stop sign": 0.75,
    "bench": 1.2,
    "fire hydrant": 0.3,
    "parking meter": 0.25,

    # Indoor Navigation
    "table": 1.2,
    "sofa": 2.0,
    "bed": 2.0,
    "toilet": 0.7,
    "tv": 1.0,
    "microwave": 0.6,
    "oven": 0.9,
    "refrigerator": 0.9,
    "sink": 0.6,

    # Personal Items
    "backpack": 0.35,
    "handbag": 0.3,
    "suitcase": 0.5,
    "umbrella": 0.9,
    "tie": 0.08,

    # Electronics
    "keyboard": 0.45,
    "mouse": 0.1,
    "remote": 0.18,
    "monitor": 0.6,

    # Food
    "banana": 0.2,
    "apple": 0.08,
    "sandwich": 0.12,
    "pizza": 0.3,

    # Animals
    "horse": 1.5,
    "cow": 1.8,
    "sheep": 1.0,
    "bird": 0.2,

    # Custom
    "stairs": 1.5
}

FOCAL_LENGTH = 600

DANGER = [
    "person",
    "car",
    "motorcycle",
    "bus",
    "truck",
    "bicycle",
    "dog",
    "stairs",
    "table",
    "sofa",
    "bed",
    "bench",
    "traffic light",
    "horse",
    "cow"
]

CONF_THRESHOLD = 0.35


def estimate_distance(label, width_pixels):
    if width_pixels <= 0:
        return 999

    known = KNOWN_WIDTHS.get(label, 0.4)
    metres = (known * FOCAL_LENGTH) / width_pixels

    return round(metres, 1)


class RealAIHandler(BaseHTTPRequestHandler):

    def _drain_request_body(self):
        te = self.headers.get('Transfer-Encoding', '')

        if "chunked" in te.lower():

            raw_data = b''

            while True:
                size_line = self.rfile.readline().strip()

                try:
                    chunk_size = int(size_line, 16)
                except ValueError:
                    break

                if chunk_size == 0:
                    self.rfile.readline()
                    break

                raw_data += self.rfile.read(chunk_size)
                self.rfile.readline()

            return raw_data

        else:
            length = int(self.headers.get('Content-Length', 0))

            if length > 0:
                return self.rfile.read(length)

        return b''

    def do_POST(self):

        try:
            raw = self._drain_request_body()

            frame = None

            ct = self.headers.get('Content-Type', '')

            if 'multipart' in ct:

                boundary = ct.split('boundary=')[-1].encode()
                parts = raw.split(b'--' + boundary)

                for part in parts:

                    if b'filename' in part:

                        img_data = part.split(
                            b'\r\n\r\n', 1
                        )[-1].rstrip(b'\r\n--')

                        arr = np.frombuffer(
                            img_data,
                            np.uint8
                        )

                        frame = cv2.imdecode(
                            arr,
                            cv2.IMREAD_COLOR
                        )

                        break

            else:

                try:
                    body = json.loads(raw)

                    b64 = body.get('image', '')

                    if ',' in b64:
                        b64 = b64.split(',')[1]

                    img_bytes = base64.b64decode(b64)

                    arr = np.frombuffer(
                        img_bytes,
                        np.uint8
                    )

                    frame = cv2.imdecode(
                        arr,
                        cv2.IMREAD_COLOR
                    )

                except:
                    pass

            if frame is None:

                self.send_json({
                    "success": False,
                    "error": "Could not decode image",
                    "top_alert": "",
                    "topPriorityAlert": "",
                    "detections": []
                })

                return

            frame_height, frame_width = frame.shape[:2]

            gray = cv2.cvtColor(
                frame,
                cv2.COLOR_BGR2GRAY
            )

            brightness = float(np.mean(gray))

            low_light = brightness < 60

            results = model(
                frame,
                conf=CONF_THRESHOLD,
                verbose=False
            )

            detections = []

            for r in results:

                for box in r.boxes:

                    label = model.names[int(box.cls[0])]
                    conf = float(box.conf[0])

                    x1, y1, x2, y2 = map(
                        int,
                        box.xyxy[0]
                    )

                    width_px = x2 - x1

                    dist = estimate_distance(
                        label,
                        width_px
                    )

                    steps = max(
                        1,
                        int(dist / 0.75)
                    )

                    danger = label in DANGER

                    center_x = (x1 + x2) // 2

                    # Direction detection
                    if center_x < frame_width / 3:
                        direction = "left"

                    elif center_x < (2 * frame_width / 3):
                        direction = "center"

                    else:
                        direction = "right"

                    spoken = (
                        f"{'Warning! ' if danger else ''}"
                        f"{label.capitalize()} "
                        f"on the {direction}, "
                        f"{dist} metres ahead"
                    )

                    detections.append({
                        "label": label,
                        "confidence": round(conf, 2),

                        "distance_metres": dist,
                        "distanceMetres": dist,

                        "distance_footsteps": steps,
                        "distanceFootsteps": steps,

                        "priority": "high"
                        if danger else "normal",

                        "direction": direction,

                        "spoken_text": spoken,
                        "spokenText": spoken,

                        "bbox": [x1, y1, x2, y2]
                    })

            detections.sort(
                key=lambda d: (
                    0 if d["label"] in DANGER else 1,
                    d["distance_metres"]
                )
            )

            detections = detections[:3]

            top_alert = ""

            if detections:
                top_alert = detections[0]["spoken_text"]

            elif low_light:
                top_alert = (
                    "Warning: low light, "
                    "please use a flashlight"
                )

            print(
                f"[REAL AI] Detected "
                f"{len(detections)} objects. "
                f"Alert: {top_alert}"
            )

            self.send_json({

                "success": True,

                "top_alert": top_alert,
                "topAlert": top_alert,
                "topPriorityAlert": top_alert,

                "low_light": low_light,
                "lowLight": low_light,

                "brightness": brightness,

                "detections": detections
            })

        except Exception as e:

            print(f"[REAL AI] Error: {e}")

            self.send_json({
                "success": False,
                "error": str(e),
                "top_alert": "",
                "topPriorityAlert": "",
                "detections": []
            })

    def do_GET(self):

        self.send_json({
            "status": "ok",
            "model": "yolov8n",
            "real_detection": True
        })

    def do_OPTIONS(self):

        self.send_response(200)

        self.send_header(
            'Access-Control-Allow-Origin',
            '*'
        )

        self.send_header(
            'Access-Control-Allow-Methods',
            'POST,GET,OPTIONS'
        )

        self.send_header(
            'Access-Control-Allow-Headers',
            '*'
        )

        self.end_headers()

    def send_json(self, data):

        body = json.dumps(data).encode()

        self.send_response(200)

        self.send_header(
            'Content-Type',
            'application/json'
        )

        self.send_header(
            'Content-Length',
            len(body)
        )

        self.send_header(
            'Access-Control-Allow-Origin',
            '*'
        )

        self.end_headers()

        self.wfile.write(body)

    def log_message(self, f, *a):
        pass


print("Real AI Engine running on port 8000...")

HTTPServer(
    ('0.0.0.0', 8000),
    RealAIHandler
).serve_forever()