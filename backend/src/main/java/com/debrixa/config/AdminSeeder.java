package com.debrixa.config;

import com.debrixa.entity.Role;
import com.debrixa.entity.User;
import com.debrixa.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Seeds the single initial admin account from environment variables (ADMIN_EMAIL, ADMIN_PASSWORD, ADMIN_NAME).
 * Never hardcodes credentials, never auto-promotes a publicly registered account, and never logs password values.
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
        String email = props.getAdmin().getEmail() != null ? props.getAdmin().getEmail().trim().toLowerCase() : "";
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

        Optional<User> existingOpt = userRepository.findByEmailIgnoreCase(email);
        if (existingOpt.isPresent()) {
            User existing = existingOpt.get();
            if (existing.getRole() != Role.ADMIN) {
                log.warn("Existing non-admin user already uses configured ADMIN_EMAIL; refusing to auto-promote.");
                return;
            }
            boolean passwordMatches = existing.getPasswordHash() != null
                    && passwordEncoder.matches(password, existing.getPasswordHash());
            if (!passwordMatches && props.getAdmin().isSyncPassword()) {
                existing.setPasswordHash(passwordEncoder.encode(password));
                existing.setAuthProvider("LOCAL");
                existing.setGoogleSub(null);
                userRepository.save(existing);
                log.info("Admin password synchronized from environment configuration.");
            } else if (!passwordMatches) {
                log.warn("Existing admin password differs from ADMIN_PASSWORD env var. Set ADMIN_SYNC_PASSWORD=true once to reset it.");
            } else if (existing.getGoogleSub() != null) {
                existing.setGoogleSub(null);
                existing.setAuthProvider("LOCAL");
                userRepository.save(existing);
                log.info("Cleared OAuth link from admin account; password login enforced.");
            }
            return;
        }

        User admin = new User();
        admin.setName(name);
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setAuthProvider("LOCAL");
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);
        log.info("Initial admin account created from environment configuration.");
    }
}
