package com.visionaid.controller;

import com.visionaid.entity.DetectionHistory;
import com.visionaid.entity.User;
import com.visionaid.repository.DetectionHistoryRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * REST controller for browsing and managing the detection-history log.
 *
 * <p>All endpoints are secured by JWT (enforced globally in
 * {@link com.visionaid.security.SecurityConfig}). Every read/delete is
 * scoped to the authenticated device — users cannot access each other's records.
 *
 * <p>Base path: {@code /api/history}
 */
@RestController
@RequestMapping("/api/history")
@RequiredArgsConstructor
@Slf4j
public class HistoryController {

    private final DetectionHistoryRepository historyRepository;

    // ── GET /api/history ─────────────────────────────────────────────────────

    /**
     * Returns the 50 most-recent detection records for the authenticated device,
     * sorted newest first.
     *
     * <p>Response fields per record:
     * {@code id, topPriorityAlert, objectDetected, isDangerObject,
     * brightness, lowLight, createdAt}
     *
     * @param user the authenticated device owner (injected from JWT)
     * @return list of up to 50 history summaries
     */
    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getHistory(
            @AuthenticationPrincipal User user) {

        List<DetectionHistory> records =
                historyRepository.findByUserOrderByTimestampDesc(
                        user, PageRequest.of(0, 50));

        List<Map<String, Object>> body = records.stream()
                .map(this::toSummary)
                .toList();

        return ResponseEntity.ok(body);
    }

    // ── GET /api/history/{id} ────────────────────────────────────────────────

    /**
     * Returns a single detection record by id.
     *
     * @param id   the record primary key
     * @param user the authenticated device owner
     * @return the record, or 404 if not found / belongs to another device
     */
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getHistoryById(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {

        return historyRepository.findById(id)
                .filter(r -> r.getUser().getId().equals(user.getId()))
                .map(r -> ResponseEntity.ok(toSummary(r)))
                .orElse(ResponseEntity.notFound().build());
    }

    // ── DELETE /api/history/{id} ─────────────────────────────────────────────

    /**
     * Deletes a single record owned by the authenticated device.
     *
     * @param id   the record primary key
     * @param user the authenticated device owner
     * @return {@code {success:true, message:"Deleted"}} or 404
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteHistoryById(
            @PathVariable Long id,
            @AuthenticationPrincipal User user) {

        return historyRepository.findById(id)
                .filter(r -> r.getUser().getId().equals(user.getId()))
                .map(r -> {
                    historyRepository.delete(r);
                    log.info("[HistoryController] Deleted record {} for device {}",
                            id, user.getDeviceId());
                    return ResponseEntity.ok(
                            Map.<String, Object>of(
                                    "success", true,
                                    "message", "Deleted"));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // ── DELETE /api/history/clear ────────────────────────────────────────────

    /**
     * Deletes ALL detection records for the authenticated device.
     *
     * @param user the authenticated device owner
     * @return {@code {success:true, message:"X records deleted"}}
     */
    @DeleteMapping("/clear")
    @Transactional
    public ResponseEntity<Map<String, Object>> clearHistory(
            @AuthenticationPrincipal User user) {

        int deleted = historyRepository.deleteAllByUser(user);
        log.info("[HistoryController] Cleared {} records for device {}",
                deleted, user.getDeviceId());
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", deleted + " records deleted"));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /**
     * Maps a {@link DetectionHistory} entity to the lightweight summary map
     * returned by the list and single-record endpoints.
     */
    private Map<String, Object> toSummary(DetectionHistory r) {
        return Map.of(
                "id",               r.getId(),
                "topPriorityAlert", r.getTopPriorityAlert() != null ? r.getTopPriorityAlert() : "",
                "objectDetected",   r.getObjectDetected(),
                "isDangerObject",   r.isDangerObject(),
                "brightness",       r.getBrightness() != null ? r.getBrightness() : 0f,
                "lowLight",         r.isLowLight(),
                "createdAt",        r.getTimestamp() != null
                                        ? r.getTimestamp().toString()
                                        : LocalDateTime.now().toString()
        );
    }
}
