package com.visionaid.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Response body returned by {@code POST /api/detect}.
 *
 * <p>This is the final payload the mobile client uses to generate the
 * spoken audio alert. The {@link #topPriorityAlert} field contains a
 * single human-readable sentence ready for text-to-speech, while
 * {@link #detections} carries the full structured result set.
 */
@Data
@Builder
public class DetectionResponse {

    /** {@code true} when the AI engine responded successfully. */
    private boolean success;

    /**
     * The most important spoken alert for the current frame.
     * Example: {@code "Car detected, ahead, 2 footsteps away"}.
     */
    private String topPriorityAlert;

    /** Whether the camera image is too dark for reliable detection. */
    private boolean lowLight;

    /** Mean brightness value of the frame (0 – 255). */
    private double brightness;

    /** Estimated frames per second at the AI engine side. */
    private double fps;

    /** Whether this frame was skipped (cached result reused). */
    private boolean frameSkipped;

    /** Full list of confirmed detections returned by YOLO26-Nano + MiDaS. */
    private List<DetectedObject> detections;

    // ── Nested DTO ────────────────────────────────────────────────────────────

    /**
     * One detected object with distance, danger flag, and spoken text.
     */
    @Data
    @Builder
    public static class DetectedObject {

        /** COCO class label (e.g. {@code "person"}, {@code "bottle"}). */
        private String label;

        /** Confidence-tiered label for TTS (e.g. {@code "possible bottle"}). */
        private String displayLabel;

        /** Detection confidence [0.0 – 1.0]. */
        private double confidence;

        /** Estimated distance in metres from the MiDaS depth estimator. */
        private double distanceMetres;

        /** Distance expressed as footsteps (1 step ≈ 0.75 m). */
        private int distanceFootsteps;

        /** {@code "danger"} or {@code "normal"}. */
        private String priority;

        /**
         * Human-readable spoken sentence for this object.
         * Example: {@code "Clear car on your left, 1 footstep away"}.
         */
        private String spokenText;

        /** {@code true} when STAL (Small Target Awareness Logic) was activated. */
        private boolean smallTarget;
    }
}
