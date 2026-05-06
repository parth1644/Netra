package com.visionaid.controller;

import com.visionaid.dto.AuthResponse;
import com.visionaid.dto.RegisterRequest;
import com.visionaid.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for invisible device-based authentication.
 *
 * <p>There is no traditional login UI. The mobile app sends its unique Device UUID
 * on first launch; the server registers the device and returns a JWT.
 * Subsequent calls with the same UUID re-issue a fresh JWT (idempotent).
 *
 * <p>Base path: {@code /api/auth}
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * Registers a new device or re-authenticates an existing one.
     *
     * <p>This endpoint is intentionally public (no JWT required) so a fresh
     * device can bootstrap itself on first launch.
     *
     * <p>Request body example:
     * <pre>{@code
     * {
     *   "deviceId": "550e8400-e29b-41d4-a716-446655440000",
     *   "name": "Ravi Kumar",
     *   "emergencyContact": "+91-9876543210"
     * }
     * }</pre>
     *
     * <p>Response example:
     * <pre>{@code
     * {
     *   "token": "eyJhbGciOiJIUzI1NiJ9...",
     *   "deviceId": "550e8400-e29b-41d4-a716-446655440000",
     *   "newUser": true
     * }
     * }</pre>
     *
     * @param request the {@link RegisterRequest} containing the device UUID
     * @return {@link AuthResponse} with the JWT and registration flag
     */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.registerOrAuthenticate(request);
        return ResponseEntity.ok(response);
    }
}
