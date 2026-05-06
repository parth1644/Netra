package com.visionaid.dto;

import lombok.Builder;
import lombok.Data;

/**
 * Response body for {@code POST /api/auth/register}.
 *
 * <p>Contains the JWT the device must include in all subsequent requests
 * as {@code Authorization: Bearer <token>}.
 */
@Data
@Builder
public class AuthResponse {

    /** Compact JWT string — subject is the device UUID. */
    private String token;

    /** Echo of the registered device ID. */
    private String deviceId;

    /** {@code true} if this was a new registration; {@code false} if re-authenticated. */
    private boolean newUser;
}
