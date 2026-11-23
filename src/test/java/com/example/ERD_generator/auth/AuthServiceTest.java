package com.example.ERD_generator.auth;

import com.example.ERD_generator.support.UnitTest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.ERD_generator.auth.dto.AuthPayload;
import com.example.ERD_generator.auth.dto.AuthRequest;
import com.example.ERD_generator.auth.dto.AuthResponse;
import com.example.ERD_generator.auth.dto.SignupRequest;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserDetails;
import com.example.ERD_generator.user.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("signup creates user without default workspace and returns token payload")
    void signup_success() {
        SignupRequest request = new SignupRequest("Alice", " alice@example.com ", "password123");
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
        when(jwtProvider.createAccessToken(1L, Role.USER)).thenReturn("jwt-token");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        AuthPayload payload = authService.signup(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();

        assertThat(savedUser.getEmail()).isEqualTo("alice@example.com");
        assertThat(savedUser.getName()).isEqualTo("Alice");
        assertThat(savedUser.getPassword()).isEqualTo("encoded-password");
        assertThat(savedUser.getRole()).isEqualTo(Role.USER);
        assertThat(savedUser.getWorkSpaces()).isEmpty();
        assertThat(savedUser.getSelectedWorkSpace()).isNull();

        assertThat(payload.token()).isEqualTo("jwt-token");
        assertThat(payload.response())
                .extracting(AuthResponse::id, AuthResponse::name, AuthResponse::email, AuthResponse::role)
                .containsExactly(1L, "Alice", "alice@example.com", "USER");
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

        AuthPayload payload = authService.login(new AuthRequest(" alice@example.com ", "password123"));

        assertThat(payload.token()).isEqualTo("jwt-token");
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
}
