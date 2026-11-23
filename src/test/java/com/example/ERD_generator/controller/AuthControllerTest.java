package com.example.ERD_generator.controller;

import com.example.ERD_generator.support.UnitTest;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ERD_generator.auth.AuthCookieManager;
import com.example.ERD_generator.auth.AuthService;
import com.example.ERD_generator.auth.CustomUserDetailsService;
import com.example.ERD_generator.auth.dto.AuthPayload;
import com.example.ERD_generator.auth.dto.AuthResponse;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Duration;

@ExtendWith(MockitoExtension.class)
@UnitTest
@DisplayName("인증 API")
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private CustomUserDetailsService userDetailsService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService, userDetailsService,
                new AuthCookieManager(true, 900_000, Duration.ofDays(30)))).build();
    }

    @Test
    @DisplayName("POST /login redirects to workspace selection and stores auth cookie")
    void handleLogin_success() throws Exception {
        User user = User.builder()
                .email("alice@example.com")
                .password("encoded-password")
                .name("Alice")
                .role(Role.USER)
                .build();
        user.setId(3L);
        UserDetails userDetails = new UserDetails(user);

        when(authService.login(any())).thenReturn(
                new AuthPayload("jwt-token", "refresh-token", new AuthResponse(3L, "Alice", "alice@example.com", "USER"))
        );
        when(userDetailsService.loadUserByUsername("alice@example.com")).thenReturn(userDetails);

        MvcResult result = mockMvc.perform(post("/login")
                        .param("email", "alice@example.com")
                        .param("password", "password123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/workspace/select"))
                .andExpect(cookie().value("AUTH_TOKEN", "jwt-token"))
                .andExpect(cookie().value("REFRESH_TOKEN", "refresh-token"))
                .andReturn();

        Object securityContext = result.getRequest().getSession(false)
                .getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);

        verify(authService).login(any());
        verify(userDetailsService).loadUserByUsername("alice@example.com");
        org.assertj.core.api.Assertions.assertThat(securityContext).isNotNull();
    }

    @Test
    @DisplayName("POST /login redirects back to login when credentials are invalid")
    void handleLogin_failure() throws Exception {
        when(authService.login(any())).thenThrow(new IllegalArgumentException("invalid email or password"));

        mockMvc.perform(post("/login")
                        .param("email", "alice@example.com")
                        .param("password", "wrong-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("loginError", "invalid email or password"));
    }

    @Test
    @DisplayName("POST /api/auth/signup returns auth response")
    void signup_returnsResponse() throws Exception {
        when(authService.signup(any())).thenReturn(
                new AuthResponse(5L, "Alice", "alice@example.com", "USER")
        );

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice",
                                  "email": "alice@example.com",
                                  "password": "password123"
                                }
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.name").value("Alice"))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    @DisplayName("POST /api/auth/logout clears auth cookie")
    void logout_clearsCookie() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isNoContent())
                .andExpect(cookie().value("AUTH_TOKEN", ""))
                .andExpect(cookie().maxAge("AUTH_TOKEN", 0))
                .andExpect(cookie().maxAge("REFRESH_TOKEN", 0));
    }
}
