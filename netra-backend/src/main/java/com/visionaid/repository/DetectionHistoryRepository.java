package com.visionaid.repository;

import com.visionaid.entity.DetectionHistory;
import com.visionaid.entity.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Spring Data JPA repository for {@link DetectionHistory} safety logs.
 */
@Repository
public interface DetectionHistoryRepository extends JpaRepository<DetectionHistory, Long> {

    /**
     * Retrieves all detection events for a user, newest first.
     *
     * @param user the authenticated user
     * @return list of detection records ordered by timestamp descending
     */
    List<DetectionHistory> findByUserOrderByTimestampDesc(User user);

    /**
     * Retrieves the most recent N detection events for a user, newest first.
     * Used by {@code GET /api/history} to return the last 50 records.
     *
     * @param user     the authenticated user
     * @param pageable pagination spec (e.g. PageRequest.of(0, 50))
     * @return paged list of detection records ordered by timestamp descending
     */
    List<DetectionHistory> findByUserOrderByTimestampDesc(User user, Pageable pageable);

    /**
     * Deletes all detection records belonging to the given user.
     * Used by {@code DELETE /api/history/clear}.
     *
     * @param user the authenticated user
     * @return number of records deleted
     */
    @Modifying
    @Query("DELETE FROM DetectionHistory d WHERE d.user = :user")
    int deleteAllByUser(@Param("user") User user);

    /**
     * Counts danger-object detections for a user within a time window.
     * Used by {@link com.visionaid.service.SafetyAnalyticsService} to decide
     * whether to flag the user for caregiver notification.
     *
     * @param user      the user to analyse
     * @param since     start of the analysis window (typically 24 h ago)
     * @return number of danger-object detections in the window
     */
    @Query("""
            SELECT COUNT(d) FROM DetectionHistory d
            WHERE d.user = :user
              AND d.dangerObject = true
              AND d.timestamp >= :since
            """)
    long countDangerDetectionsSince(@Param("user") User user,
                                    @Param("since") LocalDateTime since);

    /**
     * Returns all users who have at least one danger detection since a given
     * timestamp.  Used to batch-process analytics without loading all records.
     *
     * @param since the start of the look-back window
     * @return distinct list of affected users
     */
    @Query("""
            SELECT DISTINCT d.user FROM DetectionHistory d
            WHERE d.dangerObject = true
              AND d.timestamp >= :since
            """)
    List<User> findUsersWithDangerDetectionsSince(@Param("since") LocalDateTime since);
}
