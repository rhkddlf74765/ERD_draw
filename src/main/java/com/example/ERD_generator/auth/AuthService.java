package com.example.ERD_generator.auth;

import com.example.ERD_generator.auth.dto.AuthRequest;
import com.example.ERD_generator.auth.dto.AuthPayload;
import com.example.ERD_generator.auth.dto.AuthResponse;
import com.example.ERD_generator.auth.dto.SignupRequest;
import com.example.ERD_generator.auth.dto.TokenRefreshResult;
import com.example.ERD_generator.auth.session.RefreshRotation;
import com.example.ERD_generator.auth.session.RefreshRotationStatus;
import com.example.ERD_generator.auth.session.RefreshSessionStore;
import com.example.ERD_generator.auth.session.RefreshToken;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserDetails;
import com.example.ERD_generator.user.UserRepository;
import java.util.Optional;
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
    private final RefreshSessionStore refreshSessionStore;
    private final LoginAttemptLimiter loginAttemptLimiter;

    /**
     * 회원을 등록한다. 가입만으로는 로그인되지 않으므로 토큰이나 세션을 만들지 않는다.
     *
     * @param request 가입 정보
     * @return 가입한 사용자 정보
     * @throws IllegalArgumentException 입력이 유효하지 않거나 이미 가입된 이메일인 경우
     */
    @Transactional
    public AuthResponse signup(SignupRequest request) {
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
        return toResponse(savedUser);
    }

    /**
     * 비밀번호를 확인하고 이 기기의 세션과 Access 토큰을 발급한다.
     * 시도 횟수는 사용자를 찾기 전에 세어, 없는 이메일도 같은 한도로 막는다.
     *
     * @param request 이메일과 비밀번호
     * @return 쿠키로 내려보낼 토큰과 사용자 정보
     * @throws IllegalArgumentException  입력이 비어 있거나 이메일 또는 비밀번호가 틀린 경우
     * @throws LoginRateLimitedException 같은 이메일의 연속 실패가 한도에 도달한 경우. 비밀번호를 확인하지 않는다
     * @throws AuthStoreUnavailableException Redis에 접근하지 못한 경우
     */
    @Transactional(readOnly = true)
    public AuthPayload login(AuthRequest request) {
        if (request == null || isBlank(request.email()) || isBlank(request.password())) {
            throw new IllegalArgumentException("email and password are required");
        }

        String email = request.email().trim();
        loginAttemptLimiter.recordAttempt(email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new IllegalArgumentException("invalid email or password");
        }

        loginAttemptLimiter.reset(email);
        String refreshToken = refreshSessionStore.create(user.getId()).value();
        String accessToken = jwtProvider.createAccessToken(user.getId(), user.getRole());
        return new AuthPayload(accessToken, refreshToken, toResponse(user));
    }

    /**
     * Refresh 토큰을 회전하고 새 Access 토큰을 발급한다.
     * 역할은 DB의 최신 값을 쓰므로 권한 변경이 다음 재발급부터 반영된다.
     * 세션은 있는데 사용자가 삭제되었으면 세션을 폐기하고 거부한다.
     *
     * 사용자는 회전하기 전에 조회한다. 회전한 뒤에 DB 조회가 실패하면 새 토큰을 전달하지 못한 채 이전 토큰만 남고,
     * 유예 시간이 지나 그 토큰을 다시 내면 재사용으로 판단되어 정상 사용자의 세션이 폐기되기 때문이다.
     *
     * @param presented 제출된 Refresh 토큰
     * @return 재발급 결과
     * @throws AuthStoreUnavailableException Redis에 접근하지 못한 경우
     */
    @Transactional(readOnly = true)
    public TokenRefreshResult refresh(RefreshToken presented) {
        Optional<Long> userId = refreshSessionStore.findUserId(presented);
        if (userId.isEmpty()) {
            return new TokenRefreshResult(TokenRefreshResult.Status.REJECTED, null, null);
        }

        Optional<User> user = userRepository.findById(userId.get());
        if (user.isEmpty()) {
            refreshSessionStore.revoke(presented);
            return new TokenRefreshResult(TokenRefreshResult.Status.REJECTED, null, null);
        }

        RefreshRotation rotation = refreshSessionStore.rotate(presented);
        if (rotation.status() == RefreshRotationStatus.GRACE) {
            return new TokenRefreshResult(TokenRefreshResult.Status.IN_PROGRESS, null, null);
        }
        if (rotation.status() != RefreshRotationStatus.ROTATED) {
            return new TokenRefreshResult(TokenRefreshResult.Status.REJECTED, null, null);
        }

        String accessToken = jwtProvider.createAccessToken(user.get().getId(), user.get().getRole());
        return new TokenRefreshResult(TokenRefreshResult.Status.REFRESHED, accessToken, rotation.token().value());
    }

    /**
     * 이 기기의 세션만 폐기한다. 같은 사용자의 다른 기기는 로그인 상태를 유지한다.
     *
     * @param token 이 기기의 Refresh 토큰
     * @throws AuthStoreUnavailableException Redis에 접근하지 못한 경우. 세션이 남아 있으므로 로그아웃 성공으로 처리하면 안 된다
     */
    public void logout(RefreshToken token) {
        refreshSessionStore.revoke(token);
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
