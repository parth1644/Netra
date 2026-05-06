package com.visionaid.repository;

import com.visionaid.entity.User;
import com.visionaid.entity.UserSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for {@link UserSettings} accessibility preferences.
 */
@Repository
public interface UserSettingsRepository extends JpaRepository<UserSettings, Long> {

    /**
     * Retrieves the settings record for the given user.
     *
     * @param user the authenticated user
     * @return an {@link Optional} containing the settings, or empty if not yet set
     */
    Optional<UserSettings> findByUser(User user);
}
