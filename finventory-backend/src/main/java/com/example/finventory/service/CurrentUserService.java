package com.example.finventory.service;

import com.example.finventory.domain.User;
import com.example.finventory.repository.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * CurrentUserService
 *
 * <p><b>Responsibility:</b> the single place that turns "whoever Spring
 * Security says is authenticated for this request" into the
 * corresponding {@link User} entity. Every service that needs to record
 * "who did this" (stock movements, transactions) calls {@link
 * #getCurrentUser()} instead of touching {@code SecurityContextHolder}
 * directly.</p>
 */
@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User getCurrentUser() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException(
                        "Authenticated username '" + username + "' has no matching User row"));
    }
}
