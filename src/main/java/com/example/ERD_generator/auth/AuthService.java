package com.example.ERD_generator.auth;

import com.example.ERD_generator.application.dto.requestDTO.classifier.DisplayMode;
import com.example.ERD_generator.auth.dto.AuthRequest;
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
            throw new IllegalArgumentException("이미 등록된 이메일입니다.");
        }

        User user = User.builder()
                .name(request.name().trim())
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .build();

        user.addWorkSpace(WorkSpace.builder()
                .name("기본 Workspace")
                .dslContent("[{\"lineNumber\":0,\"content\":\"\",\"indent\":0}]")
                .displayMode(DisplayMode.DUAL_MODEL)
                .realtimeEnabled(true)
                .build());

        User savedUser = userRepository.save(user);
        return issuePayload(savedUser);
    }

    @Transactional(readOnly = true)
    public AuthPayload login(AuthRequest request) {
        if (request == null || isBlank(request.email()) || isBlank(request.password())) {
            throw new IllegalArgumentException("이메일과 비밀번호를 입력해야 합니다.");
        }

        // email로 계정 조회
        User user = userRepository.findByEmail(request.email().trim())
                .orElseThrow(() -> new IllegalArgumentException("이메일 또는 비밀번호가 올바르지 않습니다."));

        // 비밀번호 검증
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new IllegalArgumentException("이메일 또는 비밀번호가 올바르지 않습니다.");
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
            throw new IllegalArgumentException("이름, 이메일, 비밀번호를 모두 입력해야 합니다.");
        }
        if (request.password().length() < 8) {
            throw new IllegalArgumentException("비밀번호는 8자 이상이어야 합니다.");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public record AuthPayload(
            String token,
            AuthResponse response
    ) {
    }
}
