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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AdminBootstrapService implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapService.class);

    private final UserRepository userRepository;
    private final CartRepository cartRepository;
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
            CartRepository cartRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.cartRepository = cartRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        // Enforce single admin requirement
        long adminCount = userRepository.countByRole(Role.ADMIN);

        if (adminCount == 0) {
            // Read initial password from environment variable PUGAZH_ADMIN_INITIAL_PASSWORD first,
            // then fallback to configured property, then a strong default
            String envPassword = System.getenv("PUGAZH_ADMIN_INITIAL_PASSWORD");
            String rawPassword = (envPassword != null && !envPassword.trim().isEmpty())
                    ? envPassword.trim()
                    : ((configuredPassword != null && !configuredPassword.trim().isEmpty())
                            ? configuredPassword.trim()
                            : "VasanthAdmin@2026");

            String passwordHash = passwordEncoder.encode(rawPassword);

            User admin = new User();
            admin.setFullName(adminName);
            admin.setEmail(adminEmail);
            admin.setPhone(adminPhone);
            admin.setPasswordHash(passwordHash);
            admin.setRole(Role.ADMIN);
            admin.setAccountStatus("ACTIVE");

            userRepository.save(admin);
            log.info("Pugazh Tex: Single Administrator account provisioned successfully [{} - {}]", adminName, adminEmail);
        } else {
            Optional<User> existingAdmin = userRepository.findByRole(Role.ADMIN);
            existingAdmin.ifPresent(admin ->
                log.info("Pugazh Tex: Single Administrator verified in database [{} - {}]", admin.getFullName(), admin.getEmail())
            );
        }

        // Provision/ensure demo member Priya Sundaram (priya@example.com / Priya@123)
        Optional<User> priyaOpt = userRepository.findByEmail("priya@example.com");
        if (priyaOpt.isPresent()) {
            User priya = priyaOpt.get();
            priya.setPasswordHash(passwordEncoder.encode("Priya@123"));
            priya.setRole(Role.MEMBER);
            priya.setAccountStatus("ACTIVE");
            userRepository.save(priya);
            if (cartRepository.findByUser_Id(priya.getId()).isEmpty()) {
                cartRepository.save(new Cart(priya));
            }
            log.info("Pugazh Tex: Demo Member Priya verified with active credentials [priya@example.com]");
        } else {
            User priya = new User("Priya Sundaram", "priya@example.com", "9876543210", passwordEncoder.encode("Priya@123"), Role.MEMBER);
            User saved = userRepository.save(priya);
            cartRepository.save(new Cart(saved));
            log.info("Pugazh Tex: Demo Member Priya created [priya@example.com]");
        }
    }
}
