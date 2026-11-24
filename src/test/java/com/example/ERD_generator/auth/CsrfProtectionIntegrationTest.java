package com.example.ERD_generator.auth;

import static com.example.ERD_generator.auth.AuthTokenFlowIntegrationTest.csrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * 실제 보안 필터 체인으로 CSRF 토큰의 발급, 검증, 교체를 검증한다.
 */
@DisplayName("CSRF 보호")
class CsrfProtectionIntegrationTest extends AbstractIntegrationTest {

    private static final String CSRF_COOKIE = "XSRF-TOKEN";
    private static final String CSRF_HEADER = "X-XSRF-TOKEN";
    private static final String PASSWORD = "password123";
    private static final Pattern FORM_TOKEN = Pattern.compile("name=\"_csrf\"\\s+value=\"([^\"]+)\"");

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter securityFilterChain;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilterChain).build();
    }

    /**
     * 로그인 페이지를 열었을 때 브라우저가 받는 토큰 쿠키와 폼의 숨은 값을 돌려준다.
     *
     * @return 쿠키 값과 폼 값
     * @throws Exception 요청에 실패한 경우
     */
    private LoginForm openLoginPage() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(get("/login")).andReturn().getResponse();
        Matcher matcher = FORM_TOKEN.matcher(response.getContentAsString());
        assertThat(matcher.find()).isTrue();
        return new LoginForm(response.getCookie(CSRF_COOKIE).getValue(), matcher.group(1));
    }

    private record LoginForm(String cookie, String formValue) {
    }

    private String signup() throws Exception {
        String email = "csrf-" + UUID.randomUUID() + "@example.com";
        mockMvc.perform(post("/api/auth/signup").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Tester\",\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"));
        return email;
    }

    private String setCookie(MockHttpServletResponse response, String name) {
        return response.getHeaders(HttpHeaders.SET_COOKIE).stream()
                .filter(header -> header.startsWith(name + "="))
                .reduce((first, second) -> second)
                .orElseThrow();
    }

    @Nested
    @DisplayName("토큰 발급")
    class Issue {

        @Test
        @DisplayName("처음 페이지를 열면 JS가 읽을 수 있는 CSRF 쿠키를 받는다")
        void pageIssuesReadableCookie() throws Exception {
            // when
            MockHttpServletResponse response = mockMvc.perform(get("/workspace/select")).andReturn().getResponse();

            // then
            Cookie cookie = response.getCookie(CSRF_COOKIE);
            assertThat(cookie.isHttpOnly()).isFalse();
            assertThat(cookie.getSecure()).isTrue();
            assertThat(cookie.getAttribute("SameSite")).isEqualTo("Lax");
        }

        @Test
        @DisplayName("로그인 폼에는 쿠키 값과 다른 가린 토큰이 숨은 필드로 들어간다")
        void loginFormHasMaskedToken() throws Exception {
            // when
            LoginForm form = openLoginPage();

            // then
            assertThat(form.formValue()).isNotBlank().isNotEqualTo(form.cookie());
        }
    }

    @Nested
    @DisplayName("토큰 검증")
    class Verify {

        @Test
        @DisplayName("토큰 없는 쓰기 요청은 403이다")
        void missingTokenRejected() throws Exception {
            // when
            int status = mockMvc.perform(post("/api/auth/logout")).andReturn().getResponse().getStatus();

            // then
            assertThat(status).isEqualTo(403);
        }

        @Test
        @DisplayName("헤더 값이 쿠키와 다르면 403이다")
        void mismatchedTokenRejected() throws Exception {
            // when
            int status = mockMvc.perform(post("/api/auth/logout")
                            .cookie(new Cookie(CSRF_COOKIE, "cookie-value"))
                            .header(CSRF_HEADER, "other-value"))
                    .andReturn().getResponse().getStatus();

            // then
            assertThat(status).isEqualTo(403);
        }

        @Test
        @DisplayName("쿠키 없이 헤더만 보내면 403이다")
        void headerWithoutCookieRejected() throws Exception {
            // when
            int status = mockMvc.perform(post("/api/auth/logout").header(CSRF_HEADER, "guessed-value"))
                    .andReturn().getResponse().getStatus();

            // then
            assertThat(status).isEqualTo(403);
        }

        @Test
        @DisplayName("쿠키와 같은 값을 헤더로 보내면 통과한다")
        void matchingHeaderAccepted() throws Exception {
            // when
            int status = mockMvc.perform(post("/api/auth/logout").with(csrf()))
                    .andReturn().getResponse().getStatus();

            // then
            assertThat(status).isEqualTo(204);
        }

        @Test
        @DisplayName("로그인 폼의 숨은 토큰으로 로그인할 수 있다")
        void loginFormTokenAccepted() throws Exception {
            // given
            String email = signup();
            LoginForm form = openLoginPage();

            // when
            MockHttpServletResponse response = mockMvc.perform(post("/login")
                            .cookie(new Cookie(CSRF_COOKIE, form.cookie()))
                            .param("_csrf", form.formValue())
                            .param("email", email)
                            .param("password", PASSWORD))
                    .andReturn().getResponse();

            // then
            assertThat(response.getRedirectedUrl()).isEqualTo("/workspace/select");
        }

        @Test
        @DisplayName("토큰 없는 로그인 폼 제출은 403이고 로그인되지 않는다")
        void loginWithoutTokenRejected() throws Exception {
            // given
            String email = signup();

            // when
            MockHttpServletResponse response = mockMvc.perform(post("/login")
                            .param("email", email)
                            .param("password", PASSWORD))
                    .andReturn().getResponse();

            // then
            assertThat(response.getStatus()).isEqualTo(403);
            assertThat(response.getCookie("AUTH_TOKEN")).isNull();
        }
    }

    @Nested
    @DisplayName("토큰 교체")
    class Rotate {

        @Test
        @DisplayName("로그인에 성공하면 CSRF 토큰이 새 값으로 바뀐다")
        void loginRotatesToken() throws Exception {
            // given
            String email = signup();

            // when
            MockHttpServletResponse response = mockMvc.perform(post("/login").with(csrf())
                            .param("email", email)
                            .param("password", PASSWORD))
                    .andReturn().getResponse();

            // then
            assertThat(setCookie(response, CSRF_COOKIE))
                    .doesNotStartWith(CSRF_COOKIE + "=test-csrf-token;")
                    .doesNotStartWith(CSRF_COOKIE + "=;");
        }

        @Test
        @DisplayName("로그아웃하면 CSRF 토큰이 새 값으로 바뀐다")
        void logoutRotatesToken() throws Exception {
            // when
            MockHttpServletResponse response = mockMvc.perform(post("/api/auth/logout").with(csrf()))
                    .andReturn().getResponse();

            // then
            assertThat(setCookie(response, CSRF_COOKIE))
                    .doesNotStartWith(CSRF_COOKIE + "=test-csrf-token;")
                    .doesNotStartWith(CSRF_COOKIE + "=;");
        }
    }
}
