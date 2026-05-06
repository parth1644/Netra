# Netra 👁️
> Netra (नेत्र) — AI-powered assistive navigation for the visually impaired.  
> Netra means Eye in Sanskrit/Hindi/Marathi.

![Python](https://img.shields.io/badge/Python-3.10+-3776AB?style=flat-square&logo=python&logoColor=white)
![Java](https://img.shields.io/badge/Java-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![FastAPI](https://img.shields.io/badge/FastAPI-0.110-009688?style=flat-square&logo=fastapi&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.x-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![YOLO](https://img.shields.io/badge/YOLO26--Nano-NMS--Free-FF6F00?style=flat-square)
![MiDaS](https://img.shields.io/badge/MiDaS-Depth_AI-7B68EE?style=flat-square)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?style=flat-square&logo=mysql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=flat-square&logo=docker&logoColor=white)
![JWT](https://img.shields.io/badge/Auth-JWT-black?style=flat-square&logo=jsonwebtokens)

---

## What It Does

Netra is a real-time assistive system that helps visually impaired users navigate safely using their phone camera.

- 🔍 **Detects objects** in real-time using **YOLO26-Nano** (NMS-Free, STAL-enhanced)
- 📏 **Estimates distance** using **MiDaS** monocular depth AI
- 🔊 **Returns spoken alerts** ready for text-to-speech: `"Dog ahead, 1 footstep away"`
- 💡 **Low-light detection** warns users when the camera feed is too dark
- 📜 **Detection history** stored per device for caregiver review
- 🔐 **JWT authentication** — device UUID acts as invisible credential (no login UI)

---

## System Architecture

```
┌─────────────────────────────────────────────┐
│              Mobile App (Android)            │
│  - Captures camera frame every N ms         │
│  - Sends base64 image via HTTPS              │
│  - Plays spoken alert via TTS engine        │
└────────────────┬────────────────────────────┘
                 │  POST /api/detect/base64
                 │  Authorization: Bearer <JWT>
                 ▼
┌─────────────────────────────────────────────┐
│       Netra Backend  :8080                   │
│  - JWT validation & device auth             │
│  - Forwards image to Netra AI Engine        │
│  - Saves detection to MySQL history         │
│  - Returns structured JSON alert            │
└────────────┬────────────────────────────────┘
             │  POST /detect/base64 (internal)
             ▼
┌─────────────────────────────────────────────┐
│       Netra AI Engine  :8000                 │
│  - YOLO26-Nano object detection             │
│  - MiDaS monocular depth estimation         │
│  - Deduplication (best confidence/label)    │
│  - Priority queue → spoken alert sentence   │
└─────────────────────────────────────────────┘
             │  Detections + top alert
             ▼
┌─────────────────────────────────────────────┐
│           MySQL Database  :3306              │
│  - users (device_id, emergency_contact)     │
│  - detection_history (per-device log)       │
│  - user_settings (speech rate, volume)      │
└─────────────────────────────────────────────┘
```

---

## Tech Stack

| Layer | Technology | Purpose |
|-------|-----------|---------|
| AI Engine | Python 3.10 + FastAPI | REST server for YOLO26 + MiDaS inference |
| Object Detection | YOLO26-Nano (NMS-Free) | Real-time object detection at low latency |
| Depth Estimation | MiDaS Small | Monocular depth → distance in metres |
| Backend | Spring Boot 3.x (Java 17) | Auth, history, settings, orchestration |
| Auth | JWT (JJWT 0.12) | Stateless device-UUID authentication |
| Database | MySQL 8.0 + Spring Data JPA | Persistent detection history & settings |
| Containerisation | Docker + Docker Compose | One-command full-stack deployment |
| Build tool (Java) | Maven Wrapper (mvnw) | Reproducible builds without Maven install |
| HTTP Client | Spring WebClient (reactive) | Non-blocking calls from Netra Backend → AI Engine |

---

## API Reference

### 🔓 Public Endpoints (no JWT)

| Method | URL | Description |
|--------|-----|-------------|
| `POST` | `/api/auth/register` | Device self-registration → returns JWT |
| `GET` | `/api/health` | Health probe — DB + Netra AI Engine status |

### 🔐 Authenticated Endpoints (Bearer JWT)

| Method | URL | Description |
|--------|-----|-------------|
| `POST` | `/api/detect` | Upload camera frame (multipart/form-data) |
| `POST` | `/api/detect/base64` | Upload frame as base64 JSON — **mobile primary** |
| `GET` | `/api/detect/analytics` | Danger-detection count last 24 h |
| `GET` | `/api/history` | Last 50 detection records, newest first |
| `GET` | `/api/history/{id}` | Single detection record |
| `DELETE` | `/api/history/{id}` | Delete one record |
| `DELETE` | `/api/history/clear` | Delete all records for this device |
| `GET` | `/api/settings` | Get accessibility settings |
| `PUT` | `/api/settings` | Update settings (speechRate: 50–300) |

### 🐍 Netra AI Engine Direct (internal — no auth)

| Method | URL | Description |
|--------|-----|-------------|
| `GET` | `/health` | YOLO + MiDaS model status |
| `POST` | `/detect` | Multipart image → deduplicated detections |
| `POST` | `/detect/base64` | Base64 image → deduplicated detections |
| `GET` | `/settings` | Current config.py values |

---

## Quick Start

### Method 1 — Docker (Recommended)

> Prerequisites: Docker Desktop installed and running.

```bash
# 1. Clone the repo
git clone https://github.com/YOUR_USERNAME/Netra.git
cd Netra

# 2. Add your YOLO model weights (not included in repo — too large)
cp path/to/yolo26n.pt ./VisionAid/yolo26n.pt

# 3. Start all services
docker compose up --build

# 4. Verify everything is running
curl http://localhost:8080/api/health
```

Expected response:
```json
{
  "status":     "UP",
  "springBoot": "running",
  "database":   "connected",
  "aiEngine":   "http://netra-ai:8000",
  "version":    "1.0.0"
}
```

---

### Method 2 — Manual (Development)

**Step 1 — Start the Netra AI Engine**
```bash
cd VisionAid
pip install -r requirements.txt
uvicorn api_server:app --host 0.0.0.0 --port 8000 --reload
# Running at: http://localhost:8000
```

**Step 2 — Start the Netra Backend** (new terminal)
```bash
cd visionaid-backend
./mvnw spring-boot:run
# Running at: http://localhost:8080
```

**Step 3 — MySQL** must be running locally on port 3306 with:
- Database: `netra_db`
- User: `netra_user` / Password: `netra_pass`

---

### Method 3 — Mobile App Developer Setup

If you're building the Android/Flutter app and connecting to a dev laptop on the same Wi-Fi:

1. Find your laptop IP:
   - Windows: `ipconfig` → look for IPv4 under your Wi-Fi adapter
   - macOS/Linux: `ifconfig` → look for `inet` under `en0`

2. In your mobile app config, change:
   ```
   API_BASE_URL = "http://192.168.1.X:8080"
   ```
   *(Replace `X` with your actual IP)*

3. Make sure both devices are on the **same Wi-Fi network**

4. Test with:
   ```
   curl http://192.168.1.X:8080/api/health
   ```

---

## Project Structure

```
Netra/                              ← root project folder
│
├── docker-compose.yml              ← orchestrates all 3 services
├── README.md                       ← this file
├── .gitignore
├── API_DOCS.md                     ← full API documentation for mobile devs
│
├── VisionAid/                      ← Python FastAPI Netra AI Engine
│   ├── Dockerfile.python
│   ├── api_server.py               ← FastAPI endpoints + deduplication
│   ├── detector.py                 ← YOLO26-Nano inference + STAL
│   ├── depth_estimator.py          ← MiDaS monocular depth estimation
│   ├── priority_queue.py           ← danger-first alert prioritisation
│   ├── light_monitor.py            ← low-light frame detection
│   ├── audio_alert.py              ← TTS sentence builder
│   ├── config.py                   ← all tunable constants
│   ├── main.py                     ← standalone CLI runner
│   ├── exporter.py                 ← TFLite INT8 export helper
│   ├── requirements.txt
│   └── yolo26n.pt                  ← model weights (NOT in git)
│
└── visionaid-backend/              ← Spring Boot 3.x Netra Backend
    ├── Dockerfile
    ├── pom.xml
    ├── mvnw.cmd
    └── src/main/java/com/visionaid/
        ├── NetraApplication.java
        ├── config/
        │   └── WebClientConfig.java
        ├── controller/
        │   ├── AuthController.java         ← POST /api/auth/register
        │   ├── DetectionController.java    ← POST /api/detect
        │   ├── HistoryController.java      ← GET/DELETE /api/history
        │   ├── SettingsController.java     ← GET/PUT /api/settings
        │   └── HealthController.java       ← GET /api/health
        ├── dto/
        ├── entity/
        ├── repository/
        ├── security/
        │   ├── SecurityConfig.java         ← JWT + CORS config
        │   ├── JwtAuthFilter.java
        │   └── JwtUtil.java
        └── service/
```

---

## Resume Bullet Points

> Copy these directly into your résumé / LinkedIn / portfolio.

- **Built Netra**, an end-to-end AI assistive navigation system using YOLO26-Nano (NMS-Free) and MiDaS depth estimation, delivering real-time spoken object-distance alerts ("Car ahead, 2 footsteps away") for visually impaired users via a FastAPI + Spring Boot microservice architecture.

- **Designed a stateless JWT authentication flow** for a device-first mobile backend in Spring Boot 3.x, with MySQL-backed per-device detection history, accessibility settings, and a 24-hour danger-analytics endpoint consumed by a caregiver dashboard.

- **Containerised a 3-service stack** (Netra AI Engine, Netra Backend, MySQL) with Docker Compose, implementing health-check gating, named volume persistence, and CORS policies that allow same-network mobile clients to connect without configuration.
