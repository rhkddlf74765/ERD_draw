package com.example.ERD_generator.controller;

import com.example.ERD_generator.support.UnitTest;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ERD_generator.auth.AuthCookieManager;
import com.example.ERD_generator.auth.AuthService;
import com.example.ERD_generator.auth.SecurityErrorHandler;
import com.example.ERD_generator.auth.dto.AuthPayload;
import com.example.ERD_generator.auth.dto.AuthResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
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

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService,
                new AuthCookieManager(true, 900_000, Duration.ofDays(30)), new CookieCsrfTokenRepository(),
                new SecurityErrorHandler())).build();
    }

    @Test
    @DisplayName("로그인에 성공하면 서버 세션 없이 토큰 쿠키를 받고 워크스페이스 선택으로 이동한다")
    void handleLogin_success() throws Exception {
        // given
        when(authService.login(any())).thenReturn(
                new AuthPayload("jwt-token", "refresh-token", new AuthResponse(3L, "Alice", "alice@example.com", "USER"))
        );

        // when
        MvcResult result = mockMvc.perform(post("/login")
                        .param("email", "alice@example.com")
                        .param("password", "password123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/workspace/select"))
                .andExpect(cookie().value("AUTH_TOKEN", "jwt-token"))
                .andExpect(cookie().value("REFRESH_TOKEN", "refresh-token"))
                .andReturn();

        // then
        org.assertj.core.api.Assertions.assertThat(result.getRequest().getSession(false)).isNull();
    }

    @Test
    @DisplayName("로그인에 실패하면 입력값을 담지 않은 오류 표시와 함께 로그인 화면으로 돌아간다")
    void handleLogin_failure() throws Exception {
        when(authService.login(any())).thenThrow(new IllegalArgumentException("invalid email or password"));

        mockMvc.perform(post("/login")
                        .param("email", "alice@example.com")
                        .param("password", "wrong-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Nested
    @DisplayName("로그인 뒤 실습으로 이어가기")
    class PracticeNext {

        @Test
        @DisplayName("next=practice로 로그인하면 실습을 바로 시작하는 주소로 이동한다")
        void loginWithPracticeNext_redirectsToPracticeStart() throws Exception {
            // given
            when(authService.login(any())).thenReturn(
                    new AuthPayload("jwt-token", "refresh-token", new AuthResponse(3L, "Alice", "alice@example.com", "USER"))
            );

            // when & then
            mockMvc.perform(post("/login")
                            .param("email", "alice@example.com")
                            .param("password", "password123")
                            .param("next", "practice"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/workspace/select?start=practice"));
        }

        @Test
        @DisplayName("next가 practice가 아니면 그 값을 무시하고 워크스페이스 선택으로 이동한다")
        void loginWithOtherNext_ignoresIt() throws Exception {
            // given
            when(authService.login(any())).thenReturn(
                    new AuthPayload("jwt-token", "refresh-token", new AuthResponse(3L, "Alice", "alice@example.com", "USER"))
            );

            // when & then
            mockMvc.perform(post("/login")
                            .param("email", "alice@example.com")
                            .param("password", "password123")
                            .param("next", "https://evil.example"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/workspace/select"));
        }

        @Test
        @DisplayName("next=practice로 로그인에 실패하면 로그인 화면으로 돌아가도 실습으로 이어지는 값을 유지한다")
        void loginFailureWithPracticeNext_keepsNext() throws Exception {
            // given
            when(authService.login(any())).thenThrow(new IllegalArgumentException("invalid email or password"));

            // when & then
            mockMvc.perform(post("/login")
                            .param("email", "alice@example.com")
                            .param("password", "wrong-password")
                            .param("next", "practice"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?error&next=practice"));
        }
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
