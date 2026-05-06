# Netra — API Documentation

> **For the mobile app developer.**  
> Base URL: `http://<your-server-ip>:8080`  
> All requests/responses use `Content-Type: application/json` unless stated otherwise.

---

## Authentication

Netra uses **JWT Bearer tokens**. After registering, include the token in every protected request:

```
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

The token does **not expire** by default (session lives until the device re-registers). Store it securely in SharedPreferences / Keystore.

---

## Endpoints

---

### POST /api/auth/register

**Auth required:** ❌ No  
**Description:** Registers a new device and returns a JWT. Call this once on first app launch, then store the token.

**Request body:**
```json
{
  "deviceId": "550e8400-e29b-41d4-a716-446655440000",
  "name": "Ravi",
  "emergencyContact": "+91-9876543210"
}
```

| Field | Type | Required | Notes |
|-------|------|----------|-------|
| `deviceId` | string | ✅ | Unique device UUID — use `UUID.randomUUID()` (Android) |
| `name` | string | ❌ | Optional display name |
| `emergencyContact` | string | ❌ | Phone or email for caregiver alerts |

**Success response — 200 OK:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiI1NTBlODQwMC1lMjliLTQxZDQtYTcxNi00NDY2NTU0NDAwMDAiLCJpYXQiOjE3MTM4NDUwMDB9.abcXYZ",
  "deviceId": "550e8400-e29b-41d4-a716-446655440000"
}
```

**Error responses:**
| Status | Reason |
|--------|--------|
| 400 | `deviceId` is blank or exceeds 64 chars |

---

### POST /api/detect/base64 ⭐ **(Primary mobile endpoint)**

**Auth required:** ✅ Bearer JWT  
**Description:** Send a camera frame as a base64-encoded string. Returns the top spoken alert plus full detection list. This is the main endpoint your app calls in a loop.

**Request body:**
```json
{
  "image": "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD..."
}
```

| Field | Type | Required | Notes |
|-------|------|----------|-------|
| `image` | string | ✅ | Base64 JPEG/PNG. Data-URI prefix (`data:image/jpeg;base64,`) is optional — both accepted. Max 5 MB. |

**Success response — 200 OK:**
```json
{
  "success": true,
  "topPriorityAlert": "Car detected, ahead, 2 footsteps away",
  "lowLight": false,
  "brightness": 148.3,
  "fps": 11.4,
  "frameSkipped": false,
  "detections": [
    {
      "label": "car",
      "displayLabel": "car",
      "confidence": 0.912,
      "distanceMetres": 1.5,
      "distanceFootsteps": 2,
      "priority": "danger",
      "spokenText": "Car detected, ahead, 2 footsteps away",
      "smallTarget": false
    },
    {
      "label": "person",
      "displayLabel": "person",
      "confidence": 0.743,
      "distanceMetres": 3.0,
      "distanceFootsteps": 4,
      "priority": "danger",
      "spokenText": "Person on your left, 4 footsteps away",
      "smallTarget": false
    }
  ]
}
```

| Response Field | Type | Description |
|----------------|------|-------------|
| `topPriorityAlert` | string | **Play this via TTS immediately.** Empty string if nothing detected. |
| `lowLight` | boolean | `true` → warn user: "Low light detected" |
| `brightness` | number | Frame brightness 0–255 |
| `fps` | number | Netra AI Engine processing speed |
| `frameSkipped` | boolean | `true` → cached result reused (no inference ran) |
| `detections` | array | Up to 5 unique objects, sorted by priority+confidence |

**Error responses:**
| Status | Reason |
|--------|--------|
| 400 | Invalid base64 string |
| 401 | Missing or invalid JWT |
| 413 | Image exceeds 5 MB |
| 503 | Netra AI Engine is down (FastAPI not reachable) |

**Recommended polling interval:** 500–1000 ms (the server skips every 2nd frame internally to reduce CPU load).

---

### GET /api/settings

**Auth required:** ✅ Bearer JWT  
**Description:** Fetch the device's current accessibility settings. Call on app startup to restore user preferences.

**Request body:** None

**Success response — 200 OK:**
```json
{
  "speechRate": 160,
  "alertVolume": 0.8,
  "languagePreference": "en-US"
}
```

| Field | Type | Description |
|-------|------|-------------|
| `speechRate` | int | Text-to-speech speed in words/min (50–300) |
| `alertVolume` | float | Audio volume 0.0–1.0 |
| `languagePreference` | string | BCP-47 language code e.g. `"en-US"`, `"hi-IN"` |

**Error responses:**
| Status | Reason |
|--------|--------|
| 401 | Missing or invalid JWT |

---

### PUT /api/settings

**Auth required:** ✅ Bearer JWT  
**Description:** Update accessibility settings. Only include fields you want to change. `speechRate` is validated to be in range 50–300.

**Request body:**
```json
{
  "speechRate": 200,
  "alertVolume": 0.9,
  "languagePreference": "hi-IN"
}
```

**Success response — 200 OK:**
```json
{
  "speechRate": 200,
  "alertVolume": 0.9,
  "languagePreference": "hi-IN"
}
```

**Error responses:**
| Status | Reason |
|--------|--------|
| 400 | `speechRate` outside 50–300 range |
| 401 | Missing or invalid JWT |

**Example error body (400):**
```json
{
  "error": "speechRate must be between 50 and 300, got 400"
}
```

---

### GET /api/history

**Auth required:** ✅ Bearer JWT  
**Description:** Returns the last 50 detection records for this device, sorted newest first. Use this to show the caregiver a recent safety log.

**Request body:** None

**Success response — 200 OK:**
```json
[
  {
    "id": 142,
    "topPriorityAlert": "Car detected, ahead, 2 footsteps away",
    "objectDetected": "car",
    "isDangerObject": true,
    "brightness": 148.3,
    "lowLight": false,
    "createdAt": "2026-04-23T11:30:15"
  },
  {
    "id": 141,
    "topPriorityAlert": "Dog on your left, 3 footsteps away",
    "objectDetected": "dog",
    "isDangerObject": false,
    "brightness": 102.1,
    "lowLight": false,
    "createdAt": "2026-04-23T11:29:52"
  }
]
```

**Error responses:**
| Status | Reason |
|--------|--------|
| 401 | Missing or invalid JWT |

---

### DELETE /api/history/clear

**Auth required:** ✅ Bearer JWT  
**Description:** Permanently deletes ALL detection history for this device. Use with a confirmation dialog.

**Request body:** None

**Success response — 200 OK:**
```json
{
  "success": true,
  "message": "142 records deleted"
}
```

**Error responses:**
| Status | Reason |
|--------|--------|
| 401 | Missing or invalid JWT |

---

### GET /api/health

**Auth required:** ❌ No  
**Description:** Check if the Netra Backend is reachable and all services are up. Call this before starting the main detection loop to give the user a meaningful error if the server is down.

**Request body:** None

**Success response — 200 OK:**
```json
{
  "status":     "UP",
  "springBoot": "running",
  "database":   "connected",
  "aiEngine":   "http://netra-ai:8000",
  "version":    "1.0.0"
}
```

| Field | Meaning |
|-------|---------|
| `status` | Always `"UP"` if Netra Backend is responding |
| `database` | `"connected"` or `"error: <message>"` |
| `aiEngine` | The configured Netra AI Engine URL |

**Error responses:**
| Status | Reason |
|--------|--------|
| 500 | Spring Boot internal error (rare) |

---

## Quick Integration Checklist

```
□ Call POST /api/auth/register on first launch → store JWT
□ Call GET /api/health before starting camera → show error if not "UP"
□ Call GET /api/settings on startup → restore speechRate, volume, language
□ Call POST /api/detect/base64 every 500–1000 ms in camera loop
□   → Read topPriorityAlert → pass to TTS engine
□   → Check lowLight → show "Low light" warning overlay
□ Show GET /api/history in caregiver screen
□ Offer DELETE /api/history/clear button with confirmation dialog
```

---

## Common Errors

| Error | Fix |
|-------|-----|
| `401 Unauthorized` | JWT is missing or has been rotated — re-register |
| `503 Service Unavailable` | Netra AI Engine (FastAPI) is down — show "Server offline" message |
| `413 Request Entity Too Large` | Compress/resize image before sending (target < 1 MB JPEG) |
| Connection refused on health check | Wrong IP / server not started — check `API_BASE_URL` |
