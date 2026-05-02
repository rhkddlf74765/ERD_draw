package com.example.ERD_generator.auth;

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
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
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
    @DisplayName("signup creates user, default workspace, and returns token payload")
    void signup_success() {
        SignupRequest request = new SignupRequest("Alice", " alice@example.com ", "password123");
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
        when(jwtProvider.createToken("alice@example.com", Role.USER)).thenReturn("jwt-token");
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
        assertThat(savedUser.getWorkSpaces()).hasSize(1);
        assertThat(savedUser.getSelectedWorkSpace()).isSameAs(savedUser.getWorkSpaces().getFirst());
        assertThat(savedUser.getWorkSpaces().getFirst().getName()).isEqualTo("Default Workspace");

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
        when(jwtProvider.createToken("alice@example.com", Role.USER)).thenReturn("jwt-token");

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
    @DisplayName("me converts UserDetails into AuthResponse")
    void me_returnsResponse() {
        User user = User.builder()
                .email("alice@example.com")
                .password("encoded-password")
                .name("Alice")
                .role(Role.ADMIN)
                .build();
        user.setId(11L);

        AuthResponse response = authService.me(new UserDetails(user));

        assertThat(response)
                .extracting(AuthResponse::id, AuthResponse::name, AuthResponse::email, AuthResponse::role)
                .containsExactly(11L, "Alice", "alice@example.com", "ADMIN");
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
