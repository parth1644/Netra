package com.visionaid.repository;

import com.visionaid.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for {@link User} entities.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Finds a user by their unique device UUID.
     * Used during JWT authentication to load the principal.
     *
     * @param deviceId the UUID sent by the mobile device
     * @return an {@link Optional} containing the user, or empty if not registered
     */
    Optional<User> findByDeviceId(String deviceId);

    /** Returns {@code true} if the device is already registered. */
    boolean existsByDeviceId(String deviceId);
}
