package com.visionaid.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

/**
 * Represents a registered VisionAid device user.
 *
 * <p>Authentication is "invisible" — no login UI. The device UUID is the
 * sole identity credential. Spring Security wraps it in a JWT whose
 * {@code sub} claim is the {@code deviceId}.
 */
@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(columnNames = "device_id"))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    /** Auto-incremented primary key. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Unique Device UUID sent by the mobile client on first launch.
     * Acts as the sole authentication credential (no password needed).
     */
    @Column(name = "device_id", nullable = false, unique = true, length = 64)
    private String deviceId;

    /** Optional human-readable name for the user (set by caregiver). */
    @Column(length = 120)
    private String name;

    /**
     * Emergency contact phone number or email for caregiver notifications
     * triggered by {@link com.visionaid.service.SafetyAnalyticsService}.
     */
    @Column(name = "emergency_contact", length = 200)
    private String emergencyContact;
}
