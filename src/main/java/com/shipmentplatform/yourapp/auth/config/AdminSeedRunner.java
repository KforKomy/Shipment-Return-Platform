package com.shipmentplatform.yourapp.auth.config;

import com.shipmentplatform.yourapp.auth.model.Role;
import com.shipmentplatform.yourapp.auth.model.User;
import com.shipmentplatform.yourapp.auth.repository.UserRepository;
import com.shipmentplatform.yourapp.common.config.AppProperties;
import com.shipmentplatform.yourapp.common.util.SecurityTokenUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminSeedRunner implements CommandLineRunner {

    private final AppProperties appProperties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        AppProperties.Seed seed = appProperties.getSeed();
        if (!seed.isAdminEnabled()) {
            return;
        }
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }

        String adminEmail = SecurityTokenUtil.normalizeEmail(seed.getAdminEmail());
        if (adminEmail == null || adminEmail.isBlank()
                || seed.getAdminPassword() == null || seed.getAdminPassword().isBlank()) {
            log.warn("Admin seeding is enabled but APP_ADMIN_SEED_EMAIL or APP_ADMIN_SEED_PASSWORD is missing");
            return;
        }

        User admin = User.builder()
                .fullName(seed.getAdminName())
                .email(adminEmail)
                .passwordHash(passwordEncoder.encode(seed.getAdminPassword()))
                .role(Role.ADMIN)
                .isEmailVerified(true)
                .build();

        userRepository.save(admin);
        log.info("Seeded initial ADMIN account for email={}", adminEmail);
    }
}
