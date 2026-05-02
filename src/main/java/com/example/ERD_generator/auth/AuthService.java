package com.example.ERD_generator.auth;

import com.example.ERD_generator.auth.dto.AuthRequest;
import com.example.ERD_generator.auth.dto.AuthPayload;
import com.example.ERD_generator.auth.dto.AuthResponse;
import com.example.ERD_generator.auth.dto.SignupRequest;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserDetails;
import com.example.ERD_generator.user.UserRepository;
import com.example.ERD_generator.user.WorkSpace;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    @Transactional
    public AuthPayload signup(SignupRequest request) {
        validateSignupRequest(request);
        String email = request.email().trim();

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("already registered email");
        }

        User user = User.builder()
                .name(request.name().trim())
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .build();

        user.addWorkSpace(WorkSpace.builder()
                .name("Default Workspace")
                .build());

        User savedUser = userRepository.save(user);
        return issuePayload(savedUser);
    }

    @Transactional(readOnly = true)
    public AuthPayload login(AuthRequest request) {
        if (request == null || isBlank(request.email()) || isBlank(request.password())) {
            throw new IllegalArgumentException("email and password are required");
        }

        User user = userRepository.findByEmail(request.email().trim())
                .orElseThrow(() -> new IllegalArgumentException("invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new IllegalArgumentException("invalid email or password");
        }

        return issuePayload(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse me(UserDetails userDetails) {
        return toResponse(userDetails);
    }

    private AuthPayload issuePayload(User user) {
        String token = jwtProvider.createToken(user.getEmail(), user.getRole());
        return new AuthPayload(token, toResponse(new UserDetails(user)));
    }

    private AuthResponse toResponse(UserDetails userDetails) {
        return new AuthResponse(
                userDetails.getId(),
                userDetails.getDisplayName(),
                userDetails.getUsername(),
                userDetails.getRole().name()
        );
    }

    private void validateSignupRequest(SignupRequest request) {
        if (request == null || isBlank(request.name()) || isBlank(request.email()) || isBlank(request.password())) {
            throw new IllegalArgumentException("name, email and password are required");
        }
        if (request.password().length() < 8) {
            throw new IllegalArgumentException("password must be at least 8 characters");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

}
