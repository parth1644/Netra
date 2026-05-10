package com.visionaid.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
 *   <li>Accept a JPEG frame from the mobile client.</li>
 *   <li>Forward it to the Python AI engine ({@code POST /detect}).</li>
 *   <li>Read the response as a raw String — avoids the silent null that
 *       {@code bodyToMono(JsonNode.class)} can return on Content-Type mismatch.</li>
 *   <li>Parse the String with ObjectMapper, persist detections, return DTO.</li>
 * </ol>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DetectionService {

    private final WebClient.Builder webClientBuilder;
    private final DetectionHistoryRepository historyRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /** Points to the Python AI engine — configured in application.properties. */
    @Value("${netra.ai.base-url:http://localhost:8000}")
    private String aiBaseUrl;

    @Value("${netra.ai.engine.url:http://localhost:8000}")
    private String aiEngineUrl;

    /** Separate non-builder WebClient used only by detectBase64(). */
    private final WebClient webClient = WebClient.create();

    private static final Set<String> DANGER_OBJECTS = Set.of(
            "person", "car", "bicycle", "motorcycle", "truck", "bus", "dog"
    );

    private static final Duration AI_TIMEOUT = Duration.ofSeconds(15);

    // ── Public API ─────────────────────────────────────────────────────────────

    /**
     * Processes a single camera frame end-to-end.
     *
     * @param imageFile the raw JPEG from the mobile device
     * @param user      authenticated device owner
     * @return structured {@link DetectionResponse} ready for TTS
     */
    public DetectionResponse processFrame(MultipartFile imageFile, User user)
            throws IOException {

        log.info("[DetectionService] processFrame() called — {} bytes, deviceId={}",
                imageFile.getSize(), user.getDeviceId());

        // ── 1. Build multipart body ────────────────────────────────────────
        byte[] imageBytes = imageFile.getBytes();
        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("image", new ByteArrayResource(imageBytes) {
            @Override
            public String getFilename() {
                String name = imageFile.getOriginalFilename();
                return (name != null && !name.isBlank()) ? name : "frame.jpg";
            }
        }).contentType(MediaType.IMAGE_JPEG);

        // ── 2. Call AI engine (never returns null — throws on failure) ─────
        JsonNode aiResponse = callAiEngine(builder);

        // ── 3. Parse response fields ───────────────────────────────────────
        boolean success      = aiResponse.path("success").asBoolean(false);
        boolean lowLight     = aiResponse.path("low_light").asBoolean(false)
                             | aiResponse.path("lowLight").asBoolean(false);
        double  brightness   = aiResponse.path("brightness").asDouble(0);
        double  fps          = aiResponse.path("fps").asDouble(0);
        boolean frameSkipped = aiResponse.path("frame_skipped").asBoolean(false)
                             | aiResponse.path("frameSkipped").asBoolean(false);

        // Try every known field name for the alert text
        String topAlert = nodeText(aiResponse, "topPriorityAlert",
                          nodeText(aiResponse, "top_alert",
                          nodeText(aiResponse, "topAlert",
                          nodeText(aiResponse, "alert", "Object detected"))));

        log.info("[DetectionService] topAlert='{}' | success={} | lowLight={}",
                topAlert, success, lowLight);

        // ── 4. Parse detections & persist ─────────────────────────────────
        JsonNode detectionsNode = aiResponse.path("detections");
        List<DetectionResponse.DetectedObject> detectedObjects = new ArrayList<>();

        if (detectionsNode.isArray()) {
            for (JsonNode det : detectionsNode) {
                String  label        = det.path("label").asText("unknown");
                String  displayLabel = det.path("display_label").asText(label);
                double  confidence   = det.path("confidence").asDouble(0);
                double  distMetres   = det.path("distance_metres").asDouble(
                                       det.path("distanceMetres").asDouble(0));
                int     distSteps    = det.path("distance_footsteps").asInt(
                                       det.path("distanceFootsteps").asInt(0));
                String  priority     = det.path("priority").asText("normal");
                String  spokenText   = det.path("spoken_text").asText(
                                       det.path("spokenText").asText(""));
                boolean isSmall      = det.path("is_small").asBoolean(false);

                detectedObjects.add(DetectionResponse.DetectedObject.builder()
                        .label(label)
                        .displayLabel(displayLabel)
                        .confidence(confidence)
                        .distanceMetres(distMetres)
                        .distanceFootsteps(distSteps)
                        .priority(priority)
                        .spokenText(spokenText)
                        .smallTarget(isSmall)
                        .build());

                if (!frameSkipped) {
                    boolean isDanger = DANGER_OBJECTS.contains(label.toLowerCase());
                    historyRepository.save(DetectionHistory.builder()
                            .user(user)
                            .objectDetected(label)
                            .confidence((float) confidence)
                            .distanceMetres((float) distMetres)
                            .timestamp(LocalDateTime.now())
                            .dangerObject(isDanger)
                            .build());
                    log.debug("[DetectionService] Saved detection: {} | danger={}", label, isDanger);
                }
            }
        }

        // ── 5. Return DTO ─────────────────────────────────────────────────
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

    // ── Private helpers ────────────────────────────────────────────────────────

    /**
     * POSTs the image to the AI engine and returns a non-null {@link JsonNode}.
     *
     * <p><b>Why String first?</b> {@code bodyToMono(JsonNode.class)} will silently
     * return {@code null} when the response Content-Type doesn't include
     * {@code application/json} or when the body is empty. Reading as String and
     * then calling {@code objectMapper.readTree()} never silently fails.
     */
    private JsonNode callAiEngine(MultipartBodyBuilder builder) {
        // Step A: fetch raw body as String
        String raw;
        try {
            raw = webClientBuilder
                    .baseUrl(aiBaseUrl)
                    .build()
                    .post()
                    .uri("/detect")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(BodyInserters.fromMultipartData(builder.build()))
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(AI_TIMEOUT)
                    .block();

        } catch (WebClientRequestException ex) {
            log.error("[DetectionService] Cannot reach AI engine at {}: {}", aiBaseUrl, ex.getMessage());
            throw new AiServiceUnavailableException(
                    "Cannot connect to the Netra AI engine. "
                    + "Ensure the Python service is running at " + aiBaseUrl, ex);

        } catch (WebClientResponseException ex) {
            log.error("[DetectionService] AI engine returned {}: {}",
                    ex.getStatusCode(), ex.getResponseBodyAsString());
            throw new AiServiceUnavailableException(
                    "AI engine returned an error (" + ex.getStatusCode() + "): "
                    + ex.getResponseBodyAsString(), ex);
        }

        // Step B: validate raw string
        log.info("[DetectionService] Raw AI response: {}", raw);

        if (raw == null || raw.isBlank()) {
            throw new AiServiceUnavailableException(
                    "AI engine returned an empty body. "
                    + "Check that the Python/mock service is running at " + aiBaseUrl);
        }

        // Step C: parse JSON
        try {
            return objectMapper.readTree(raw);
        } catch (Exception ex) {
            log.error("[DetectionService] Cannot parse AI JSON '{}': {}", raw, ex.getMessage());
            throw new AiServiceUnavailableException(
                    "Failed to parse AI engine JSON: " + ex.getMessage(), ex);
        }
    }

    /** Returns the text of {@code node.path(field)} or {@code fallback} if missing/null. */
    private String nodeText(JsonNode node, String field, String fallback) {
        JsonNode n = node.path(field);
        return (!n.isMissingNode() && !n.isNull()) ? n.asText() : fallback;
    }

    // ── detectBase64 (legacy / web path) ──────────────────────────────────────

    public String detectBase64(String image) {
        try {
            java.util.Map<String, String> requestBody = new java.util.HashMap<>();
            requestBody.put("image", image);

            return webClient.post()
                    .uri(aiEngineUrl + "/detect/base64")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
        } catch (Exception e) {
            return "{\"success\":false,\"error\":\""
                   + e.getMessage().replace("\"", "'") + "\"}";
        }
    }
}
