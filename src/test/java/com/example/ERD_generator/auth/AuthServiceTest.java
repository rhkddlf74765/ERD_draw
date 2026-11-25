package com.example.ERD_generator.auth;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.ERD_generator.auth.dto.AuthPayload;
import com.example.ERD_generator.auth.dto.AuthRequest;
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
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
@UnitTest
@DisplayName("회원가입과 로그인")
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtProvider jwtProvider;

    @Mock
    private RefreshSessionStore refreshSessionStore;

    @Mock
    private LoginAttemptLimiter loginAttemptLimiter;

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("회원가입은 기본 워크스페이스 없이 사용자를 만들고 토큰이나 세션은 발급하지 않는다")
    void signup_success() {
        SignupRequest request = new SignupRequest("Alice", " alice@example.com ", "password123");
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        AuthResponse response = authService.signup(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();

        assertThat(savedUser.getEmail()).isEqualTo("alice@example.com");
        assertThat(savedUser.getName()).isEqualTo("Alice");
        assertThat(savedUser.getPassword()).isEqualTo("encoded-password");
        assertThat(savedUser.getRole()).isEqualTo(Role.USER);
        assertThat(savedUser.getWorkSpaces()).isEmpty();
        assertThat(savedUser.getSelectedWorkSpace()).isNull();

        assertThat(response)
                .extracting(AuthResponse::id, AuthResponse::name, AuthResponse::email, AuthResponse::role)
                .containsExactly(1L, "Alice", "alice@example.com", "USER");
        verify(refreshSessionStore, never()).create(any());
    }

    @Test
    @DisplayName("signup throws when email already exists")
    void signup_duplicateEmail_throws() {
        SignupRequest request = new SignupRequest("Alice", "alice@example.com", "password123");
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.signup(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already registered email");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("login returns token payload for valid credentials")
    void login_success() {
        User user = User.builder()
                .email("alice@example.com")
                .password("encoded-password")
                .name("Alice")
                .role(Role.USER)
                .build();
        user.setId(7L);

        when(userRepository.findByEmail("alice@example.com")).thenReturn(java.util.Optional.of(user));
        when(passwordEncoder.matches("password123", "encoded-password")).thenReturn(true);
        when(jwtProvider.createAccessToken(7L, Role.USER)).thenReturn("jwt-token");
        RefreshToken refreshToken = RefreshToken.generate();
        when(refreshSessionStore.create(7L)).thenReturn(refreshToken);

        AuthPayload payload = authService.login(new AuthRequest(" alice@example.com ", "password123"));

        assertThat(payload.accessToken()).isEqualTo("jwt-token");
        assertThat(payload.refreshToken()).isEqualTo(refreshToken.value());
        assertThat(payload.response())
                .extracting(AuthResponse::id, AuthResponse::name, AuthResponse::email, AuthResponse::role)
                .containsExactly(7L, "Alice", "alice@example.com", "USER");
    }

    @Test
    @DisplayName("login throws for invalid password")
    void login_invalidPassword_throws() {
        User user = User.builder()
                .email("alice@example.com")
                .password("encoded-password")
                .name("Alice")
                .role(Role.USER)
                .build();

        when(userRepository.findByEmail("alice@example.com")).thenReturn(java.util.Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "encoded-password")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new AuthRequest("alice@example.com", "wrong-password")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid email or password");
        verify(refreshSessionStore, never()).create(any());
    }

    @Test
    @DisplayName("재발급하면 DB의 최신 역할로 새 Access 토큰과 회전된 Refresh 토큰을 돌려준다")
    void refresh_usesLatestRole() {
        // given
        RefreshToken presented = RefreshToken.generate();
        RefreshToken rotated = presented.next();
        User user = User.builder().email("a@example.com").password("p").name("A").role(Role.ADMIN).build();
        user.setId(7L);
        when(refreshSessionStore.findUserId(presented)).thenReturn(java.util.Optional.of(7L));
        when(userRepository.findById(7L)).thenReturn(java.util.Optional.of(user));
        when(refreshSessionStore.rotate(presented))
                .thenReturn(new RefreshRotation(RefreshRotationStatus.ROTATED, 7L, rotated));
        when(jwtProvider.createAccessToken(7L, Role.ADMIN)).thenReturn("new-access");

        // when
        TokenRefreshResult result = authService.refresh(presented);

        // then
        assertThat(result).isEqualTo(new TokenRefreshResult(
                TokenRefreshResult.Status.REFRESHED, "new-access", rotated.value()));
    }

    @Test
    @DisplayName("다른 요청이 방금 재발급했으면 새 토큰 없이 진행 중으로 응답한다")
    void refresh_grace_inProgress() {
        // given
        RefreshToken presented = RefreshToken.generate();
        stubExistingUser(presented);
        when(refreshSessionStore.rotate(presented))
                .thenReturn(new RefreshRotation(RefreshRotationStatus.GRACE, 7L, null));

        // when
        TokenRefreshResult result = authService.refresh(presented);

        // then
        assertThat(result.status()).isEqualTo(TokenRefreshResult.Status.IN_PROGRESS);
        assertThat(result.accessToken()).isNull();
    }

    @Test
    @DisplayName("재사용이 탐지되면 예외 없이 거부 결과를 돌려준다")
    void refresh_reuse_rejected() {
        // given
        RefreshToken presented = RefreshToken.generate();
        stubExistingUser(presented);
        when(refreshSessionStore.rotate(presented))
                .thenReturn(new RefreshRotation(RefreshRotationStatus.REUSE_DETECTED, 7L, null));

        // when
        TokenRefreshResult result = authService.refresh(presented);

        // then
        assertThat(result.status()).isEqualTo(TokenRefreshResult.Status.REJECTED);
    }

    @Test
    @DisplayName("세션은 있지만 사용자가 삭제되었으면 회전하지 않고 세션을 폐기한 뒤 거부한다")
    void refresh_deletedUser_revokesSession() {
        // given
        RefreshToken presented = RefreshToken.generate();
        when(refreshSessionStore.findUserId(presented)).thenReturn(java.util.Optional.of(7L));
        when(userRepository.findById(7L)).thenReturn(java.util.Optional.empty());

        // when
        TokenRefreshResult result = authService.refresh(presented);

        // then
        assertThat(result.status()).isEqualTo(TokenRefreshResult.Status.REJECTED);
        verify(refreshSessionStore).revoke(presented);
        verify(refreshSessionStore, never()).rotate(any());
    }

    @Test
    @DisplayName("세션이 없으면 DB를 조회하지 않고 거부한다")
    void refresh_unknownSession_rejected() {
        // given
        RefreshToken presented = RefreshToken.generate();
        when(refreshSessionStore.findUserId(presented)).thenReturn(java.util.Optional.empty());

        // when
        TokenRefreshResult result = authService.refresh(presented);

        // then
        assertThat(result.status()).isEqualTo(TokenRefreshResult.Status.REJECTED);
        verify(userRepository, never()).findById(any());
    }

    @Test
    @DisplayName("사용자 조회가 실패하면 세션을 회전하지 않아 다음 재발급이 재사용으로 판단되지 않는다")
    void refresh_databaseFailure_keepsSession() {
        // given
        RefreshToken presented = RefreshToken.generate();
        when(refreshSessionStore.findUserId(presented)).thenReturn(java.util.Optional.of(7L));
        when(userRepository.findById(7L)).thenThrow(new DataAccessResourceFailureException("db down"));

        // when & then
        assertThatThrownBy(() -> authService.refresh(presented))
                .isInstanceOf(DataAccessResourceFailureException.class);
        verify(refreshSessionStore, never()).rotate(any());
    }

    /**
     * 세션과 사용자가 모두 있는 상태를 만든다. 회전 결과만 다른 테스트에서 쓴다.
     *
     * @param presented 제출할 토큰
     */
    private void stubExistingUser(RefreshToken presented) {
        User user = User.builder().email("a@example.com").password("p").name("A").role(Role.USER).build();
        user.setId(7L);
        when(refreshSessionStore.findUserId(presented)).thenReturn(java.util.Optional.of(7L));
        when(userRepository.findById(7L)).thenReturn(java.util.Optional.of(user));
    }

    @Test
    @DisplayName("현재 사용자 조회는 토큰의 ID로 DB에서 이름과 이메일을 읽어 돌려준다")
    void me_returnsResponse() {
        // given
        User user = User.builder()
                .email("alice@example.com")
                .password("encoded-password")
                .name("Alice")
                .role(Role.ADMIN)
                .build();
        user.setId(11L);
        when(userRepository.findById(11L)).thenReturn(java.util.Optional.of(user));

        // when
        AuthResponse response = authService.me(UserDetails.fromClaims(11L, Role.ADMIN));

        // then
        assertThat(response)
                .extracting(AuthResponse::id, AuthResponse::name, AuthResponse::email, AuthResponse::role)
                .containsExactly(11L, "Alice", "alice@example.com", "ADMIN");
    }

    @Test
    @DisplayName("토큰은 유효해도 사용자가 삭제되었으면 현재 사용자 조회는 401이다")
    void me_deletedUser_unauthorized() {
        // given
        when(userRepository.findById(11L)).thenReturn(java.util.Optional.empty());

        // when & then
        assertThatThrownBy(() -> authService.me(UserDetails.fromClaims(11L, Role.USER)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    @DisplayName("signup rejects short passwords")
    void signup_shortPassword_throws() {
        SignupRequest request = new SignupRequest("Alice", "alice@example.com", "short");

        assertThatThrownBy(() -> authService.signup(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least 8 characters");

        verify(userRepository, never()).existsByEmail(any());
    }

    @Nested
    @DisplayName("로그인 시도 제한")
    class LoginLimit {

        /**
         * ID가 있는 일반 사용자를 만든다.
         *
         * @return 사용자
         */
        private User alice() {
            User user = User.builder()
                    .email("alice@example.com")
                    .password("encoded-password")
                    .name("Alice")
                    .role(Role.USER)
                    .build();
            user.setId(7L);
            return user;
        }

        @Test
        @DisplayName("한도에 도달하면 비밀번호를 확인하지 않고 거절한다")
        void limited_skipsPasswordCheck() {
            // given
            doThrow(new LoginRateLimitedException(Duration.ofMinutes(3)))
                    .when(loginAttemptLimiter).recordAttempt("alice@example.com");

            // when & then
            assertThatThrownBy(() -> authService.login(new AuthRequest("alice@example.com", "password123")))
                    .isInstanceOf(LoginRateLimitedException.class);
            verify(passwordEncoder, never()).matches(any(), any());
            verify(refreshSessionStore, never()).create(any());
        }

        @Test
        @DisplayName("가입하지 않은 이메일도 사용자를 찾기 전에 시도로 센다")
        void unknownEmail_countsAttempt() {
            // given
            when(userRepository.findByEmail("ghost@example.com")).thenReturn(java.util.Optional.empty());

            // when
            assertThatThrownBy(() -> authService.login(new AuthRequest(" ghost@example.com ", "password123")))
                    .isInstanceOf(IllegalArgumentException.class);

            // then
            InOrder order = inOrder(loginAttemptLimiter, userRepository);
            order.verify(loginAttemptLimiter).recordAttempt("ghost@example.com");
            order.verify(userRepository).findByEmail("ghost@example.com");
        }

        @Test
        @DisplayName("로그인에 성공하면 시도 횟수를 지운다")
        void success_resetsCount() {
            // given
            when(userRepository.findByEmail("alice@example.com")).thenReturn(java.util.Optional.of(alice()));
            when(passwordEncoder.matches("password123", "encoded-password")).thenReturn(true);
            when(refreshSessionStore.create(7L)).thenReturn(RefreshToken.generate());

            // when
            authService.login(new AuthRequest("alice@example.com", "password123"));

            // then
            verify(loginAttemptLimiter).reset("alice@example.com");
        }

        @Test
        @DisplayName("비밀번호가 틀리면 시도 횟수를 지우지 않는다")
        void wrongPassword_keepsCount() {
            // given
            when(userRepository.findByEmail("alice@example.com")).thenReturn(java.util.Optional.of(alice()));
            when(passwordEncoder.matches("wrong-password", "encoded-password")).thenReturn(false);

            // when
            assertThatThrownBy(() -> authService.login(new AuthRequest("alice@example.com", "wrong-password")))
                    .isInstanceOf(IllegalArgumentException.class);

            // then
            verify(loginAttemptLimiter, never()).reset(any());
        }
    }
}
