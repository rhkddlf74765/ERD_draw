package com.example.ERD_generator.auth;

import com.example.ERD_generator.application.dto.requestDTO.classifier.DisplayMode;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.WorkSpace;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminAccountInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.auth.admin-name:Admin}")
    private String adminName;

    @Value("${app.auth.admin-password:change-me-admin}")
    private String adminPassword;

    @Value("${app.auth.admin-email:rhkddlf74765@gmail.com}")
    private String adminEmail;

    @Transactional
    @Override
    public void run(String... args) throws Exception {
        if (userRepository.existsByEmail(adminEmail)) {
            return;
        }

        User admin = User.builder()
                .name(adminName)
                .password(passwordEncoder.encode(adminPassword))
                .email(adminEmail)
                .role(Role.ADMIN)
                .build();

        admin.addWorkSpace(
                WorkSpace.builder()
                        .name("Admin WorkSpace")
                        .dslContent("[{\"lineNumber\":0,\"content\":\"\",\"indent\":0}]")
                        .displayMode(DisplayMode.DUAL_MODEL)
                        .realtimeEnabled(true)
                        .build());
        userRepository.save(admin);
    }
}
