from http.server import HTTPServer, BaseHTTPRequestHandler
import json

class MockAIHandler(BaseHTTPRequestHandler):
    def do_POST(self):
        if self.path == '/detect':
            content_length = int(self.headers.get('Content-Length', 0))
            if content_length > 0:
                self.rfile.read(content_length)
                
            self.send_response(200)
            self.send_header('Content-Type', 'application/json')
            self.end_headers()
            response = {
                "success": True,
                "low_light": False,
                "brightness": 120.0,
                "fps": 10.0,
                "frame_skipped": False,
                "top_alert": "person detected, 3 footsteps away",
                "detections": [
                    {
                        "label": "person",
                        "display_label": "person",
                        "confidence": 0.9,
                        "distance_metres": 1.5,
                        "distance_footsteps": 3,
                        "priority": "high",
                        "spoken_text": "person, 3 footsteps away",
                        "is_small": False
                    }
                ]
            }
            self.wfile.write(json.dumps(response).encode('utf-8'))
        else:
            self.send_response(404)
            self.end_headers()

    def do_GET(self):
        if self.path == '/health':
            self.send_response(200)
            self.send_header('Content-Type', 'application/json')
            self.end_headers()
            self.wfile.write(b'{"status":"ok"}')
        else:
            self.send_response(404)
            self.end_headers()

if __name__ == '__main__':
    server_address = ('', 8000)
    httpd = HTTPServer(server_address, MockAIHandler)
    print("Starting mock AI engine on port 8000...")
    httpd.serve_forever()
