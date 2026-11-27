package com.pugazhtex.service;

import com.pugazhtex.model.Cart;
import com.pugazhtex.model.Role;
import com.pugazhtex.model.User;
import com.pugazhtex.repository.CartRepository;
import com.pugazhtex.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AdminBootstrapService implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.name:Vasanthakumar}")
    private String adminName;

    @Value("${app.admin.email:svasanthakumars183@gmail.com}")
    private String adminEmail;

    @Value("${app.admin.phone:9003728704}")
    private String adminPhone;

    @Value("${app.admin.initial-password:}")
    private String configuredPassword;

    public AdminBootstrapService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        // Enforce single admin requirement: ONLY create admin if none exists. Never reset an existing admin's password.
        long adminCount = userRepository.countByRole(Role.ADMIN);

        if (adminCount == 0) {
            String rawPassword = (configuredPassword != null && !configuredPassword.isBlank())
                    ? configuredPassword.trim()
                    : System.getenv("APP_ADMIN_PASSWORD");

            if (rawPassword == null || rawPassword.isBlank()) {
                throw new IllegalStateException(
                        "Cannot provision initial ADMIN account: environment variable APP_ADMIN_PASSWORD must be set."
                );
            }

            User admin = new User();
            admin.setFullName(adminName);
            admin.setEmail(adminEmail);
            admin.setPhone(adminPhone);
            admin.setPasswordHash(passwordEncoder.encode(rawPassword));
            admin.setRole(Role.ADMIN);
            admin.setAccountStatus("ACTIVE");

            userRepository.save(admin);
            log.info("Pugazh Tex: Initial Administrator account provisioned successfully.");
        } else {
            log.info("Pugazh Tex: Existing Administrator account verified in database.");
        }
    }

    /**
     * Non-production demo member seeder. Disabled in 'prod' profile.
     * Creates priya@example.com only if absent; NEVER resets an existing user's password on boot.
     */
    @Component
    @Profile("!prod")
    public static class DemoMemberSeeder implements CommandLineRunner {

        private static final Logger demoLog = LoggerFactory.getLogger(DemoMemberSeeder.class);

        private final UserRepository userRepository;
        private final CartRepository cartRepository;
        private final PasswordEncoder passwordEncoder;
        private final String demoPassword;

        public DemoMemberSeeder(
                UserRepository userRepository,
                CartRepository cartRepository,
                PasswordEncoder passwordEncoder,
                @Value("${app.demo.member-password:Priya@123}") String demoPassword) {
            this.userRepository = userRepository;
            this.cartRepository = cartRepository;
            this.passwordEncoder = passwordEncoder;
            this.demoPassword = demoPassword;
        }

        @Override
        public void run(String... args) {
            Optional<User> priyaOpt = userRepository.findByEmail("priya@example.com");
            if (priyaOpt.isEmpty()) {
                User priya = new User(
                        "Priya Sundaram",
                        "priya@example.com",
                        "9876543210",
                        passwordEncoder.encode(demoPassword),
                        Role.MEMBER
                );
                User saved = userRepository.save(priya);
                cartRepository.save(new Cart(saved));
                demoLog.info("Pugazh Tex (non-prod): Seeded demo member account.");
            } else {
                User existing = priyaOpt.get();
                if (cartRepository.findByUser_Id(existing.getId()).isEmpty()) {
                    cartRepository.save(new Cart(existing));
                }
            }
        }
    }
}
