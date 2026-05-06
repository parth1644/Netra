package com.visionaid.service;

import com.visionaid.dto.AuthResponse;
import com.visionaid.dto.RegisterRequest;
import com.visionaid.entity.User;
import com.visionaid.entity.UserSettings;
import com.visionaid.repository.UserRepository;
import com.visionaid.repository.UserSettingsRepository;
import com.visionaid.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles device registration and re-authentication.
 *
 * <p>No password is involved — the device UUID is the sole credential.
 * On first call: creates a {@link User} + default {@link UserSettings} and
 * returns a fresh JWT. On subsequent calls with the same deviceId: returns
 * a new JWT without modifying the existing record (idempotent re-auth).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository         userRepository;
    private final UserSettingsRepository settingsRepository;
    private final JwtUtil                jwtUtil;

    /**
     * Registers a new device or re-authenticates an existing one.
     *
     * @param request the registration payload (deviceId required)
     * @return {@link AuthResponse} containing the JWT and registration status
     */
    @Transactional
    public AuthResponse registerOrAuthenticate(RegisterRequest request) {
        boolean isNew = !userRepository.existsByDeviceId(request.getDeviceId());

        User user;
        if (isNew) {
            // First-time registration — create user + default settings
            user = User.builder()
                    .deviceId(request.getDeviceId())
                    .name(request.getName())
                    .emergencyContact(request.getEmergencyContact())
                    .build();
            user = userRepository.save(user);

            // Create default accessibility settings for this user
            UserSettings settings = UserSettings.builder()
                    .user(user)
                    .speechRate(160)
                    .alertVolume(0.8f)
                    .languagePreference("en-US")
                    .build();
            settingsRepository.save(settings);

            log.info("[AuthService] New device registered: {}", request.getDeviceId());
        } else {
            // Device already registered — load existing user
            user = userRepository.findByDeviceId(request.getDeviceId()).orElseThrow();
            log.info("[AuthService] Existing device re-authenticated: {}", request.getDeviceId());
        }

        String token = jwtUtil.generateToken(user.getDeviceId());
        return AuthResponse.builder()
                .token(token)
                .deviceId(user.getDeviceId())
                .newUser(isNew)
                .build();
    }
}
