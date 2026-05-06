package com.visionaid.service;

import com.visionaid.entity.User;
import com.visionaid.repository.DetectionHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Daily scheduled task that analyses detection logs to identify users who
 * are frequently encountering danger objects.
 *
 * <p>The scheduler runs every day at 02:00 AM (configured via
 * {@code netra.analytics.cron} in {@code application.properties}).
 * It queries the {@code detection_history} table for each active user,
 * counts how many danger-object events occurred in the past 24 hours,
 * and flags users who exceed the configured threshold.
 *
 * <p>Flagging currently logs a warning. In a production system you would
 * extend {@link #flagUser(User, long)} to send an SMS/email notification
 * to the user's emergency contact.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SafetyAnalyticsService {

    private final DetectionHistoryRepository historyRepository;

    /**
     * Number of danger-object detections in 24 hours that triggers a flag.
     * Tune this based on environment and user feedback.
     */
    private static final long DANGER_THRESHOLD = 10L;

    // ── Scheduled task ────────────────────────────────────────────────────────

    /**
     * Runs the daily safety analytics pass.
     *
     * <p>Workflow:
     * <ol>
     *   <li>Find all users who had at least one danger detection in the past 24 h.</li>
     *   <li>Count their danger detections over that window.</li>
     *   <li>Flag any user whose count exceeds {@link #DANGER_THRESHOLD}.</li>
     * </ol>
     *
     * <p>Triggered by the cron expression in {@code application.properties}
     * (default: {@code 0 0 2 * * *} = 02:00 AM daily).
     */
    @Scheduled(cron = "${netra.analytics.cron}")
    public void runDailyAnalysis() {
        log.info("[SafetyAnalytics] Starting daily safety analysis …");

        LocalDateTime since = LocalDateTime.now().minusHours(24);
        List<User> atRiskUsers = historyRepository.findUsersWithDangerDetectionsSince(since);

        if (atRiskUsers.isEmpty()) {
            log.info("[SafetyAnalytics] No danger detections in the past 24 h. All clear.");
            return;
        }

        log.info("[SafetyAnalytics] Found {} user(s) with danger detections. Analysing …",
                atRiskUsers.size());

        for (User user : atRiskUsers) {
            long dangerCount = historyRepository.countDangerDetectionsSince(user, since);
            log.info("[SafetyAnalytics] User {} (device: {}) — {} danger event(s) in 24 h.",
                    user.getName() != null ? user.getName() : "Unknown",
                    user.getDeviceId(),
                    dangerCount);

            if (dangerCount >= DANGER_THRESHOLD) {
                flagUser(user, dangerCount);
            }
        }

        log.info("[SafetyAnalytics] Daily analysis complete.");
    }

    // ── Public utility ────────────────────────────────────────────────────────

    /**
     * Returns the danger-detection count for a specific user in the past 24 hours.
     * Exposed for use by REST controllers or on-demand checks.
     *
     * @param user the user to query
     * @return number of danger-object detections in the last 24 hours
     */
    public long getDangerCountLast24h(User user) {
        LocalDateTime since = LocalDateTime.now().minusHours(24);
        return historyRepository.countDangerDetectionsSince(user, since);
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    /**
     * Flags a user who has exceeded the danger-detection threshold.
     *
     * <p>Currently logs a WARNING with the user's emergency contact.
     * In production, extend this to trigger an SMS/push notification.
     *
     * @param user        the user to flag
     * @param dangerCount the number of danger events that caused the flag
     */
    private void flagUser(User user, long dangerCount) {
        String contact = user.getEmergencyContact() != null
                ? user.getEmergencyContact()
                : "no emergency contact on file";

        log.warn(
            "[SafetyAnalytics] ⚠ HIGH-RISK FLAG — User '{}' (device: {}) encountered {} danger "
            + "objects in the past 24 hours (threshold: {}). "
            + "Emergency contact: {}. ACTION REQUIRED.",
            user.getName() != null ? user.getName() : "Unknown",
            user.getDeviceId(),
            dangerCount,
            DANGER_THRESHOLD,
            contact
        );

        // TODO (production): send SMS/email to user.getEmergencyContact()
        // e.g. twilioClient.sendSms(contact, buildAlertMessage(user, dangerCount));
    }
}
