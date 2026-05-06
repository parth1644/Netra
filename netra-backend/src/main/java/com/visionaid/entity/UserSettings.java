package com.visionaid.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

/**
 * Per-user accessibility preferences stored and applied by the mobile client.
 *
 * <p>These settings are served to the phone at startup so the user's audio
 * experience is consistent across devices (speech rate, volume, language).
 */
@Entity
@Table(name = "user_settings")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserSettings {

    /** Auto-incremented primary key. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * One-to-one link to the owning {@link User}.
     * Created automatically when a new user is registered.
     */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", unique = true, nullable = false)
    private User user;

    /**
     * Text-to-speech rate (words per minute).
     * Typical range: 80 – 300. Default 160.
     */
    @Column(name = "speech_rate", nullable = false)
    private int speechRate = 160;

    /**
     * Alert audio volume (0.0 = mute, 1.0 = maximum).
     * The mobile client maps this to its system audio stream.
     */
    @Column(name = "alert_volume", nullable = false)
    private float alertVolume = 0.8f;

    /**
     * BCP-47 language tag for TTS (e.g. "en-US", "hi-IN", "ta-IN").
     * Defaults to English (US).
     */
    @Column(name = "language_preference", nullable = false, length = 10)
    private String languagePreference = "en-US";
}
