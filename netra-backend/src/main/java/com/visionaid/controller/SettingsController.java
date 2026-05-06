package com.visionaid.controller;

import com.visionaid.dto.UserSettingsDto;
import com.visionaid.entity.User;
import com.visionaid.entity.UserSettings;
import com.visionaid.repository.UserSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST controller for managing per-user accessibility preferences.
 *
 * <p>Settings are synced to the mobile app at startup so the audio experience
 * (speech rate, volume, language) is consistent across devices.
 *
 * <p>Base path: {@code /api/settings}
 */
@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class SettingsController {

    private final UserSettingsRepository settingsRepository;

    /**
     * Retrieves the accessibility settings for the authenticated user.
     *
     * @param user the authenticated device owner (from JWT)
     * @return {@link UserSettingsDto} with current preferences
     */
    @GetMapping
    public ResponseEntity<UserSettingsDto> getSettings(
            @AuthenticationPrincipal User user) {
        UserSettings s = settingsRepository.findByUser(user)
                .orElseGet(() -> defaultSettings(user));
        return ResponseEntity.ok(toDto(s));
    }

    /**
     * Updates the accessibility settings for the authenticated user.
     *
     * <p>All fields are optional — only provided fields are updated.
     *
     * @param user    the authenticated device owner (from JWT)
     * @param payload the new settings values
     * @return the updated {@link UserSettingsDto}
     */
    @PutMapping
    public ResponseEntity<?> updateSettings(
            @AuthenticationPrincipal User user,
            @RequestBody UserSettingsDto payload) {

        // Validate speechRate: must be in range [50, 300]
        if (payload.getSpeechRate() != 0
                && (payload.getSpeechRate() < 50 || payload.getSpeechRate() > 300)) {
            return ResponseEntity.badRequest().body(
                    Map.of("error",
                           "speechRate must be between 50 and 300, got " + payload.getSpeechRate()));
        }

        UserSettings settings = settingsRepository.findByUser(user)
                .orElseGet(() -> defaultSettings(user));

        if (payload.getSpeechRate() > 0)          settings.setSpeechRate(payload.getSpeechRate());
        if (payload.getAlertVolume() >= 0)         settings.setAlertVolume(payload.getAlertVolume());
        if (payload.getLanguagePreference() != null)
            settings.setLanguagePreference(payload.getLanguagePreference());

        settingsRepository.save(settings);
        return ResponseEntity.ok(toDto(settings));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private UserSettings defaultSettings(User user) {
        UserSettings s = UserSettings.builder()
                .user(user).speechRate(160).alertVolume(0.8f)
                .languagePreference("en-US").build();
        return settingsRepository.save(s);
    }

    private UserSettingsDto toDto(UserSettings s) {
        return UserSettingsDto.builder()
                .speechRate(s.getSpeechRate())
                .alertVolume(s.getAlertVolume())
                .languagePreference(s.getLanguagePreference())
                .build();
    }
}
