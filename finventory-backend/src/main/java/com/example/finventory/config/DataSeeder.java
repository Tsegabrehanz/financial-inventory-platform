package com.example.finventory.config;

import com.example.finventory.domain.Role;
import com.example.finventory.domain.User;
import com.example.finventory.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.logging.Logger;

/**
 * DataSeeder
 *
 * <p><b>Responsibility:</b> ensures the system is usable on a fresh
 * database by creating one default admin and one default staff account
 * if - and only if - no users exist yet. Solves the bootstrap problem
 * (there is no UI to create the first account). Plays no role once real
 * accounts exist.</p>
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger LOG = Logger.getLogger(DataSeeder.class.getName());
    private static final String DEFAULT_SUPER_ADMIN_PASSWORD = "ChangeMe!789";
    private static final String DEFAULT_ADMIN_PASSWORD = "ChangeMe!123";
    private static final String DEFAULT_STAFF_PASSWORD = "ChangeMe!456";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        userRepository.save(new User("superadmin", passwordEncoder.encode(DEFAULT_SUPER_ADMIN_PASSWORD), Role.SUPER_ADMIN));
        userRepository.save(new User("admin", passwordEncoder.encode(DEFAULT_ADMIN_PASSWORD), Role.ADMIN));
        userRepository.save(new User("staff", passwordEncoder.encode(DEFAULT_STAFF_PASSWORD), Role.STAFF));

        LOG.warning(() -> "Seeded default accounts - superadmin/'" + DEFAULT_SUPER_ADMIN_PASSWORD
                + "', admin/'" + DEFAULT_ADMIN_PASSWORD + "', staff/'" + DEFAULT_STAFF_PASSWORD
                + "'. CHANGE THESE PASSWORDS IMMEDIATELY in any real deployment.");
    }
}
