"""
Mock AI Engine for Netra — handles both Content-Length and chunked
Transfer-Encoding (which Spring Boot WebClient/Netty sends by default).
"""
import json
from http.server import BaseHTTPRequestHandler, HTTPServer


DETECTION_RESPONSE = {
    "success": True,
    "topPriorityAlert": "Person ahead, 2 metres",
    "top_alert": "Person ahead, 2 metres",
    "topAlert": "Person ahead, 2 metres",
    "lowLight": False,
    "low_light": False,
    "brightness": 120,
    "fps": 15.0,
    "frame_skipped": False,
    "frameSkipped": False,
    "detections": [{
        "label": "person",
        "display_label": "person",
        "confidence": 0.92,
        "distanceMetres": 2.0,
        "distance_metres": 2.0,
        "distanceFootsteps": 3,
        "distance_footsteps": 3,
        "priority": "high",
        "spokenText": "Person ahead, 2 metres",
        "spoken_text": "Person ahead, 2 metres",
        "is_small": False
    }]
}


class Handler(BaseHTTPRequestHandler):

    # ── Helpers ────────────────────────────────────────────────────────────

    def _drain_request_body(self):
        """
        Drain the incoming request body, handling BOTH:
          - Content-Length: <n>  (simple read)
          - Transfer-Encoding: chunked  (Spring Boot WebClient default)
        Without draining, the TCP socket still has data when we start writing
        the response, causing Netty to abort the connection with:
          'An established connection was aborted by the software in your host machine'
        """
        te = self.headers.get("Transfer-Encoding", "")
        cl = self.headers.get("Content-Length", None)

        if cl is not None:
            n = int(cl)
            if n > 0:
                self.rfile.read(n)
            return

        if "chunked" in te.lower():
            # RFC 7230 chunked decoding
            while True:
                size_line = self.rfile.readline().strip()
                try:
                    chunk_size = int(size_line, 16)
                except ValueError:
                    break
                if chunk_size == 0:
                    self.rfile.readline()   # trailing CRLF
                    break
                self.rfile.read(chunk_size)
                self.rfile.readline()       # CRLF after chunk data
            return

        # Unknown encoding — try Content-Length fallback (may be 0)
        # Nothing to read; proceed.

    def _send_json(self, data, status=200):
        body = json.dumps(data).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Connection", "close")
        self.end_headers()
        self.wfile.write(body)
        self.wfile.flush()

    # ── Routes ────────────────────────────────────────────────────────────

    def do_POST(self):
        self._drain_request_body()
        self._send_json(DETECTION_RESPONSE)
        print(f"[MOCK] POST {self.path} -> 200 (Person ahead, 2 metres)")

    def do_GET(self):
        self._send_json({"status": "ok", "model": "mock-yolov8n"})
        print(f"[MOCK] GET {self.path} -> 200")

    def do_OPTIONS(self):
        self.send_response(200)
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "POST,GET,OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "*")
        self.send_header("Content-Length", "0")
        self.send_header("Connection", "close")
        self.end_headers()

    def log_message(self, fmt, *args):
        print(f"[MOCK AI] {fmt % args}")


if __name__ == "__main__":
    port = 8000
    server = HTTPServer(("0.0.0.0", port), Handler)
    print(f"[MOCK AI] Running on http://0.0.0.0:{port}")
    print(f"[MOCK AI]   POST /detect  -> person detection JSON")
    print(f"[MOCK AI]   GET  /health  -> status ok")
    server.serve_forever()
