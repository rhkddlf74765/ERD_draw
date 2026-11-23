package com.example.ERD_generator.auth;

import com.example.ERD_generator.auth.dto.AuthRequest;
import com.example.ERD_generator.auth.dto.AuthPayload;
import com.example.ERD_generator.auth.dto.AuthResponse;
import com.example.ERD_generator.auth.dto.SignupRequest;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserDetails;
import com.example.ERD_generator.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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

    /**
     * 현재 사용자 정보를 DB에서 읽어 돌려준다.
     * Access 토큰에는 ID와 역할만 있으므로 이름과 이메일은 DB가 기준이다.
     *
     * @param userDetails 인증된 사용자
     * @return 사용자 정보
     * @throws ResponseStatusException 토큰은 유효하지만 사용자가 삭제된 경우 (401)
     */
    @Transactional(readOnly = true)
    public AuthResponse me(UserDetails userDetails) {
        User user = userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return toResponse(user);
    }

    /**
     * 사용자에게 Access 토큰을 발급하고 응답 정보를 함께 만든다.
     *
     * @param user 토큰을 발급할 사용자
     * @return 토큰과 사용자 정보
     */
    private AuthPayload issuePayload(User user) {
        String token = jwtProvider.createAccessToken(user.getId(), user.getRole());
        return new AuthPayload(token, toResponse(user));
    }

    /**
     * 엔티티를 API 응답으로 바꾼다.
     *
     * @param user 사용자
     * @return 응답 DTO
     */
    private AuthResponse toResponse(User user) {
        return new AuthResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name()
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
