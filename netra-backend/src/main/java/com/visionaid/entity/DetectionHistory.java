package com.visionaid.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

/**
 * Safety log entry created every time the VisionAid AI engine detects an object.
 *
 * <p>The {@link com.visionaid.service.SafetyAnalyticsService} queries these
 * records daily and flags users who repeatedly encounter danger objects.
 */
@Entity
@Table(name = "detection_history", indexes = {
    @Index(name = "idx_user_id",          columnList = "user_id"),
    @Index(name = "idx_timestamp",        columnList = "timestamp"),
    @Index(name = "idx_is_danger_object", columnList = "is_danger_object"),
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DetectionHistory {

    /** Auto-incremented primary key. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * The user whose device submitted the frame for detection.
     * Lazy-loaded to avoid N+1 in list queries.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /**
     * COCO class label returned by YOLO26-Nano
     * (e.g. "person", "car", "bottle").
     */
    @Column(name = "object_detected", nullable = false, length = 120)
    private String objectDetected;

    /** Confidence score returned by the AI engine (0.0 – 1.0). */
    @Column(name = "confidence")
    private Float confidence;

    /** Distance in metres reported by the MiDaS depth estimator. */
    @Column(name = "distance_metres")
    private Float distanceMetres;

    /**
     * The highest-priority spoken alert sentence returned by the AI engine
     * (e.g. "Car detected, ahead, 2 footsteps away").
     */
    @Column(name = "top_priority_alert", length = 512)
    private String topPriorityAlert;

    /** Frame brightness value (0–255) reported by the light monitor. */
    @Column(name = "brightness")
    private Float brightness;

    /** {@code true} when the frame was classified as low-light by the AI engine. */
    @Column(name = "low_light", nullable = false)
    private boolean lowLight;

    /** UTC timestamp of the detection event. */
    @Column(name = "timestamp", nullable = false)
    private LocalDateTime timestamp;

    /**
     * {@code true} when the detected object is in the configured danger list
     * (e.g. car, person, motorcycle). Used by the safety analytics scheduler
     * to count high-risk encounters per user.
     */
    @Column(name = "is_danger_object", nullable = false)
    private boolean dangerObject;
}
