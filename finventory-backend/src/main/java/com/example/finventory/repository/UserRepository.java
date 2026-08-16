package com.example.finventory.repository;

import com.example.finventory.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * UserRepository
 *
 * <p><b>Responsibility:</b> data access for {@link User}. Used by
 * {@code UserDetailsServiceImpl} during authentication and by services
 * that need to resolve "who is the current user" into a full entity.</p>
 */
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
}
