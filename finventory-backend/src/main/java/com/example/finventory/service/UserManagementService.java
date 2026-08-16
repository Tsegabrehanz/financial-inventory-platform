package com.example.finventory.service;

import com.example.finventory.domain.Role;
import com.example.finventory.domain.User;
import com.example.finventory.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * UserManagementService
 *
 * <p><b>Responsibility:</b> all business rules for managing user
 * accounts - creation (with password hashing, never touching a plaintext
 * password after this point), enabling/disabling logins (SUPER_ADMIN
 * only, restricted at the controller layer - see {@code UserController}),
 * and letting any authenticated user change their own password (open to
 * every role - see {@code UserController}'s {@code /me/password}
 * endpoint).</p>
 *
 * <p>Deliberately has no "delete user" or "reset another user's
 * password" operation - disabling an account (rather than deleting it)
 * preserves the audit trail of who performed which stock movements and
 * transactions, since those records reference the {@link User} who
 * performed them. Only the account owner can change their own password;
 * an admin who's locked out uses account disable/re-enable plus a fresh
 * account creation, not a password reset on someone else's behalf - a
 * deliberate, narrower surface than many systems offer, to avoid one
 * admin being able to silently take over another's account.</p>
 */
@Service
public class UserManagementService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserManagementService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User createUser(String username, String rawPassword, Role role) {
        if (userRepository.findByUsername(username).isPresent()) {
            throw new DuplicateUsernameException(username);
        }
        User user = new User(username, passwordEncoder.encode(rawPassword), role);
        return userRepository.save(user);
    }

    @Transactional
    public User setEnabled(Long userId, boolean enabled) {
        User user = userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        user.setEnabled(enabled);
        return userRepository.save(user);
    }

    @Transactional
    public void changeOwnPassword(User user, String currentPassword, String newPassword) {
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new InvalidCurrentPasswordException();
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    public List<User> findAll() {
        return userRepository.findAll();
    }
}
