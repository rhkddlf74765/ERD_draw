package com.example.ERD_generator.auth;

import com.example.ERD_generator.auth.session.RefreshSessionStore;
import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static com.example.ERD_generator.auth.AuthTokenFlowIntegrationTest.csrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 인증 저장소(Redis)가 응답하지 않을 때의 HTTP 응답을 실제 보안 필터 체인으로 검증한다.
 * 저장소만 장애를 흉내 내고 PostgreSQL과 JWT 검증은 실제로 동작한다.
 */
@DisplayName("인증 저장소 장애 응답")
class AuthStoreOutageIntegrationTest extends AbstractIntegrationTest {

    private static final String ACCESS = "AUTH_TOKEN";
    private static final String REFRESH = "REFRESH_TOKEN";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter securityFilterChain;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtProvider jwtProvider;

    @MockitoBean
    private RefreshSessionStore refreshSessionStore;

    @MockitoBean
    private LoginAttemptLimiter loginAttemptLimiter;

    private MockMvc mockMvc;

    /**
     * 모든 저장소 호출이 제한 시간 초과로 실패하게 한다.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilterChain).build();
        AuthStoreUnavailableException outage = new AuthStoreUnavailableException(new QueryTimeoutException("timeout"));
        when(refreshSessionStore.findUserId(any())).thenThrow(outage);
        when(refreshSessionStore.rotate(any())).thenThrow(outage);
        doThrow(outage).when(refreshSessionStore).revoke(any());
        doThrow(outage).when(loginAttemptLimiter).recordAttempt(anyString());
    }

    /**
     * 형식이 올바른 Refresh 쿠키를 만든다. 저장소가 응답하지 않으므로 실제 세션은 필요 없다.
     *
     * @return Refresh 쿠키
     */
    private Cookie refreshCookie() {
        return new Cookie(REFRESH, com.example.ERD_generator.auth.session.RefreshToken.generate().value());
    }

    /**
     * 응답이 인증 쿠키를 쓰거나 지우지 않았는지 확인한다.
     *
     * @param response 응답
     */
    private void assertAuthCookiesUntouched(MockHttpServletResponse response) {
        assertThat(response.getCookie(ACCESS)).isNull();
        assertThat(response.getCookie(REFRESH)).isNull();
        assertThat(response.getHeaders("Set-Cookie"))
                .noneMatch(header -> header.startsWith(ACCESS + "=") || header.startsWith(REFRESH + "="));
    }

    @Nested
    @DisplayName("재발급과 로그아웃")
    class TokenApis {

        @Test
        @DisplayName("재발급은 401이 아닌 503으로 응답하고 쿠키를 지우지 않는다")
        void refreshRespondsServiceUnavailable() throws Exception {
            // when
            MockHttpServletResponse response = mockMvc.perform(post("/api/auth/refresh").with(csrf())
                            .cookie(refreshCookie()))
                    .andReturn().getResponse();

            // then
            assertThat(response.getStatus()).isEqualTo(503);
            assertAuthCookiesUntouched(response);
        }

        @Test
        @DisplayName("로그아웃은 세션을 폐기하지 못했으므로 503으로 응답하고 쿠키를 지우지 않는다")
        void logoutRespondsServiceUnavailable() throws Exception {
            // when
            MockHttpServletResponse response = mockMvc.perform(post("/api/auth/logout").with(csrf())
                            .cookie(refreshCookie()))
                    .andReturn().getResponse();

            // then
            assertThat(response.getStatus()).isEqualTo(503);
            assertAuthCookiesUntouched(response);
        }
    }

    @Nested
    @DisplayName("로그인")
    class Login {

        @Test
        @DisplayName("폼 로그인은 비밀번호 오류 대신 503과 일시 장애 안내를 보여 준다")
        void loginShowsUnavailablePage() throws Exception {
            // when
            MockHttpServletResponse response = mockMvc.perform(post("/login").with(csrf())
                            .param("email", "a@example.com")
                            .param("password", "password123"))
                    .andReturn().getResponse();

            // then
            assertThat(response.getStatus()).isEqualTo(503);
            assertThat(response.getContentAsString()).contains("login is temporarily unavailable");
            assertAuthCookiesUntouched(response);
        }
    }

    @Nested
    @DisplayName("일반 API")
    class Access {

        @Test
        @DisplayName("Access 토큰이 유효하면 저장소 장애 중에도 API를 쓸 수 있다")
        void accessTokenStillWorks() throws Exception {
            // given
            User user = userRepository.save(User.builder()
                    .name("Outage")
                    .email("outage-" + UUID.randomUUID() + "@example.com")
                    .password("encoded")
                    .role(Role.USER)
                    .build());
            String access = jwtProvider.createAccessToken(user.getId(), Role.USER);

            // when
            int status = mockMvc.perform(get("/api/auth/me").cookie(new Cookie(ACCESS, access)))
                    .andReturn().getResponse().getStatus();

            // then
            assertThat(status).isEqualTo(200);
        }
    }
}
