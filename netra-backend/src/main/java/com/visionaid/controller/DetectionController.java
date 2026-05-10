package com.visionaid.controller;

import com.visionaid.dto.DetectionResponse;
import com.visionaid.entity.User;
import com.visionaid.exception.AiServiceUnavailableException;
import com.visionaid.service.DetectionService;
import com.visionaid.service.SafetyAnalyticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

/**
 * REST controller for the VisionAid object-detection pipeline.
 *
 * <p>All endpoints require a valid JWT (enforced by
 * {@link com.visionaid.security.SecurityConfig}).
 *
 * <p>Base path: {@code /api/detect}
 */
@RestController
@RequestMapping("/api/detect")
@RequiredArgsConstructor
@Slf4j
public class DetectionController {

    private final DetectionService       detectionService;
    private final SafetyAnalyticsService analyticsService;

    /**
     * Accepts a camera frame from the mobile client, forwards it to the
     * Python YOLO26-Nano AI engine, persists the detection history, and
     * returns a structured response including a spoken audio-alert string.
     *
     * <p>The {@code top_priority_alert} field in the response is ready for
     * immediate text-to-speech playback on the device.
     *
     * <p>Consumes: {@code multipart/form-data} with field name {@code image}.
     *
     * <p>Response example:
     * <pre>{@code
     * {
     *   "success": true,
     *   "topPriorityAlert": "Car detected, ahead, 2 footsteps away",
     *   "lowLight": false,
     *   "brightness": 145.3,
     *   "fps": 12.4,
     *   "frameSkipped": false,
     *   "detections": [ ... ]
     * }
     * }</pre>
     *
     * @param image the JPEG/PNG camera frame (multipart field: {@code image})
     * @param user  the authenticated device owner (injected from JWT)
     * @return {@link DetectionResponse} for the mobile client
     * @throws AiServiceUnavailableException (→ HTTP 503) if the AI engine is down
     * @throws IOException                   if the uploaded file cannot be read
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DetectionResponse> detect(
            @RequestParam("image") MultipartFile image,
            @AuthenticationPrincipal User user) throws IOException {

        if (image.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        log.info("[DetectionController] Frame received from device {} ({} bytes)",
                user.getDeviceId(), image.getSize());

        DetectionResponse response = detectionService.processFrame(image, user);
        return ResponseEntity.ok(response);
    }

    /**
     * Returns the danger-detection count for the authenticated user in the
     * past 24 hours. Useful for caregiver dashboards.
     *
     * <p>Response example:
     * <pre>{@code { "dangerCount24h": 7 }}</pre>
     *
     * @param user the authenticated device owner
     * @return map containing the {@code dangerCount24h} value
     */
    @GetMapping("/analytics")
    public ResponseEntity<Map<String, Object>> analytics(
            @AuthenticationPrincipal User user) {
        long count = analyticsService.getDangerCountLast24h(user);
        return ResponseEntity.ok(Map.of(
                "deviceId",       user.getDeviceId(),
                "dangerCount24h", count
        ));
    }

    @PostMapping("/base64")
    public ResponseEntity<?> detectBase64(
        @RequestBody Map<String, String> body,
        @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            String image = body.get("image");
            if (image == null || image.isEmpty()) {
                return ResponseEntity.badRequest()
                    .body(Map.of("success", false, 
                                 "error", "No image provided"));
            }
            // Forward to Python AI engine
            String result = detectionService.detectBase64(image);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.status(500)
                .body(Map.of("success", false, 
                             "error", e.getMessage()));
        }
    }
}
