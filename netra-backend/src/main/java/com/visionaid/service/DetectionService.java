package com.visionaid.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.visionaid.dto.DetectionResponse;
import com.visionaid.entity.DetectionHistory;
import com.visionaid.entity.User;
import com.visionaid.exception.AiServiceUnavailableException;
import com.visionaid.repository.DetectionHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Gateway service that orchestrates the full Netra detection pipeline.
 *
 * <p>Workflow:
 * <ol>
 *   <li>Accept an image from the mobile client via the REST controller.</li>
 *   <li>Forward the image to the Python FastAPI AI engine ({@code POST /detect}).</li>
 *   <li>Parse the JSON response from YOLO26-Nano + MiDaS.</li>
 *   <li>Persist each detection to the {@code detection_history} table.</li>
 *   <li>Return a structured {@link DetectionResponse} (with {@code topPriorityAlert})
 *       back to the mobile client for text-to-speech playback.</li>
 * </ol>
 *
 * <p>If the AI engine is unreachable or returns a non-2xx status, an
 * {@link AiServiceUnavailableException} is thrown and handled by
 * {@link com.visionaid.exception.GlobalExceptionHandler} as HTTP 503.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DetectionService {

    private final WebClient.Builder  webClientBuilder;
    private final DetectionHistoryRepository historyRepository;

    /** Configured in application.properties — points to the Python FastAPI container. */
    @Value("${netra.ai.base-url}")
    private String aiBaseUrl;

    /** Objects considered "danger" for safety-log flagging. */
    private static final Set<String> DANGER_OBJECTS = Set.of(
            "person", "car", "bicycle", "motorcycle", "truck", "bus", "dog"
    );

    /** Max wait time for the AI engine per request. */
    private static final Duration AI_TIMEOUT = Duration.ofSeconds(15);

    // ── Public API ────────────────────────────────────────────────────────────

    /**
     * Processes a single camera frame: forwards to AI engine, saves history,
     * and returns the detection result for TTS.
     *
     * @param imageFile the raw JPEG/PNG image from the mobile device
     * @param user      the authenticated device owner
     * @return structured {@link DetectionResponse} including topPriorityAlert
     * @throws AiServiceUnavailableException if the Python AI engine is unreachable
     * @throws IOException                   if the multipart file cannot be read
     */
    public DetectionResponse processFrame(MultipartFile imageFile, User user)
            throws IOException {

        // ── 1. Build multipart request for the Python engine ──────────────
        byte[] imageBytes = imageFile.getBytes();
        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("image", new ByteArrayResource(imageBytes) {
            @Override
            public String getFilename() {
                return imageFile.getOriginalFilename() != null
                        ? imageFile.getOriginalFilename() : "frame.jpg";
            }
        }).contentType(MediaType.IMAGE_JPEG);

        // ── 2. Call the AI engine ─────────────────────────────────────────
        JsonNode aiResponse = callAiEngine(builder);

        // ── 3. Parse the JSON response ────────────────────────────────────
        boolean success      = aiResponse.path("success").asBoolean(false);
        boolean lowLight     = aiResponse.path("low_light").asBoolean(false);
        double  brightness   = aiResponse.path("brightness").asDouble(0);
        double  fps          = aiResponse.path("fps").asDouble(0);
        boolean frameSkipped = aiResponse.path("frame_skipped").asBoolean(false);
        String  topAlert     = aiResponse.path("top_alert").asText("");

        JsonNode detectionsNode = aiResponse.path("detections");
        List<DetectionResponse.DetectedObject> detectedObjects = new ArrayList<>();

        if (detectionsNode.isArray()) {
            for (JsonNode det : detectionsNode) {
                String label          = det.path("label").asText("unknown");
                String displayLabel   = det.path("display_label").asText(label);
                double confidence     = det.path("confidence").asDouble(0);
                double distMetres     = det.path("distance_metres").asDouble(0);
                int    distFootsteps  = det.path("distance_footsteps").asInt(0);
                String priority       = det.path("priority").asText("normal");
                String spokenText     = det.path("spoken_text").asText("");
                boolean isSmall       = det.path("is_small").asBoolean(false);

                detectedObjects.add(DetectionResponse.DetectedObject.builder()
                        .label(label)
                        .displayLabel(displayLabel)
                        .confidence(confidence)
                        .distanceMetres(distMetres)
                        .distanceFootsteps(distFootsteps)
                        .priority(priority)
                        .spokenText(spokenText)
                        .smallTarget(isSmall)
                        .build());

                // ── 4. Persist to detection_history ───────────────────────
                if (!frameSkipped) {
                    boolean isDanger = DANGER_OBJECTS.contains(label.toLowerCase());
                    DetectionHistory record = DetectionHistory.builder()
                            .user(user)
                            .objectDetected(label)
                            .confidence((float) confidence)
                            .distanceMetres((float) distMetres)
                            .timestamp(LocalDateTime.now())
                            .dangerObject(isDanger)
                            .build();
                    historyRepository.save(record);
                    log.debug("[DetectionService] Saved detection: {} | danger={}", label, isDanger);
                }
            }
        }

        // ── 5. Build and return the response ──────────────────────────────
        return DetectionResponse.builder()
                .success(success)
                .topPriorityAlert(topAlert)
                .lowLight(lowLight)
                .brightness(brightness)
                .fps(fps)
                .frameSkipped(frameSkipped)
                .detections(detectedObjects)
                .build();
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    /**
     * Calls the Python FastAPI {@code POST /detect} endpoint via WebClient.
     *
     * @param builder multipart body containing the image
     * @return parsed JSON response tree
     * @throws AiServiceUnavailableException on connectivity failure or non-2xx response
     */
    private JsonNode callAiEngine(MultipartBodyBuilder builder) {
        try {
            return webClientBuilder
                    .baseUrl(aiBaseUrl)
                    .build()
                    .post()
                    .uri("/detect")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(BodyInserters.fromMultipartData(builder.build()))
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .timeout(AI_TIMEOUT)
                    .block();

        } catch (WebClientRequestException ex) {
            // Network-level failure (connection refused, timeout, DNS error)
            log.error("[DetectionService] Cannot reach AI engine at {}: {}", aiBaseUrl, ex.getMessage());
            throw new AiServiceUnavailableException(
                    "Cannot connect to the Netra AI engine. "
                    + "Ensure the Python service is running at " + aiBaseUrl, ex);

        } catch (WebClientResponseException ex) {
            // AI engine returned a non-2xx status (e.g. 500 from model error)
            log.error("[DetectionService] AI engine error {}: {}", ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new AiServiceUnavailableException(
                    "AI engine returned an error (" + ex.getStatusCode() + "): "
                    + ex.getResponseBodyAsString(), ex);
        }
    }
}
