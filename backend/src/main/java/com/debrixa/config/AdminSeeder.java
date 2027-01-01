package com.debrixa.config;

import com.debrixa.entity.Role;
import com.debrixa.entity.User;
import com.debrixa.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds the single initial admin account from environment variables (ADMIN_EMAIL, ADMIN_PASSWORD, ADMIN_NAME).
 * Never hardcodes credentials and never logs password values.
 */
@Component
public class AdminSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final AppProperties props;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminSeeder(AppProperties props, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.props = props;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        String email = props.getAdmin().getEmail() != null ? props.getAdmin().getEmail().trim() : "";
        String password = props.getAdmin().getPassword() != null ? props.getAdmin().getPassword() : "";
        String name = props.getAdmin().getName() != null && !props.getAdmin().getName().isBlank()
                ? props.getAdmin().getName().trim()
                : "Administrator";

        if (email.isEmpty() || password.isEmpty()) {
            log.info("ADMIN_EMAIL / ADMIN_PASSWORD not configured; skipping initial admin seeding.");
            return;
        }
        if (password.length() < 8) {
            throw new IllegalStateException("ADMIN_PASSWORD must be at least 8 characters long.");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }

        User admin = new User();
        admin.setName(name);
        admin.setEmail(email.toLowerCase());
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);
        log.info("Initial admin account created from environment configuration.");
    }
}
