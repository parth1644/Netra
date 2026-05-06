package com.visionaid.dto;

import lombok.Builder;
import lombok.Data;

/**
 * Response body for {@code GET /api/settings} and {@code PUT /api/settings}.
 */
@Data
@Builder
public class UserSettingsDto {

    /** Text-to-speech words per minute (e.g. 160). */
    private int speechRate;

    /** Alert audio volume 0.0 – 1.0. */
    private float alertVolume;

    /** BCP-47 language tag (e.g. {@code "en-US"}, {@code "hi-IN"}). */
    private String languagePreference;
}
