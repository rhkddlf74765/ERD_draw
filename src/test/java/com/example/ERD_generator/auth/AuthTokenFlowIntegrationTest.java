package com.example.ERD_generator.auth;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.UserDetails;
import com.example.ERD_generator.user.UserRepository;
import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 실제 보안 필터 체인, PostgreSQL, Redis로 로그인부터 재발급, 로그아웃까지의 흐름을 검증한다.
 * 세션 쿠키는 일부러 보내지 않아 토큰만으로 동작하는지 확인한다.
 */
@DisplayName("인증 토큰 흐름")
class AuthTokenFlowIntegrationTest extends AbstractIntegrationTest {

    private static final String ACCESS = "AUTH_TOKEN";
    private static final String REFRESH = "REFRESH_TOKEN";
    private static final String PASSWORD = "password123";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter securityFilterChain;

    @Autowired
    private UserRepository userRepository;

    private MockMvc mockMvc;

    private record Tokens(String access, String refresh) {
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilterChain).build();
    }

    /**
     * 쓰기 요청에 같은 값의 CSRF 쿠키와 헤더를 붙인다. 브라우저의 httpClient가 하는 일과 같다.
     *
     * @return 요청 후처리기
     */
    static RequestPostProcessor csrf() {
        return request -> {
            Cookie[] existing = request.getCookies();
            List<Cookie> cookies = new java.util.ArrayList<>();
            if (existing != null) {
                cookies.addAll(List.of(existing));
            }
            cookies.add(new Cookie("XSRF-TOKEN", "test-csrf-token"));
            request.setCookies(cookies.toArray(Cookie[]::new));
            request.addHeader("X-XSRF-TOKEN", "test-csrf-token");
            return request;
        };
    }

    private String signup() throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        int status = mockMvc.perform(post("/api/auth/signup").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Tester\",\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andReturn().getResponse().getStatus();
        assertThat(status).isEqualTo(200);
        return email;
    }

    private Tokens login(String email) throws Exception {
        MockHttpServletResponse response = mockMvc.perform(post("/login").with(csrf())
                        .param("email", email)
                        .param("password", PASSWORD))
                .andReturn().getResponse();
        assertThat(response.getRedirectedUrl()).isEqualTo("/workspace/select");
        return tokensFrom(response);
    }

    private Tokens tokensFrom(MockHttpServletResponse response) {
        return new Tokens(response.getCookie(ACCESS).getValue(), response.getCookie(REFRESH).getValue());
    }

    private MockHttpServletResponse refresh(String refreshToken) throws Exception {
        return mockMvc.perform(post("/api/auth/refresh").with(csrf()).cookie(new Cookie(REFRESH, refreshToken)))
                .andReturn().getResponse();
    }

    private int meStatus(String accessToken) throws Exception {
        return mockMvc.perform(get("/api/auth/me").cookie(new Cookie(ACCESS, accessToken)))
                .andReturn().getResponse().getStatus();
    }

    private String setCookie(MockHttpServletResponse response, String name) {
        List<String> headers = response.getHeaders(HttpHeaders.SET_COOKIE);
        return headers.stream().filter(header -> header.startsWith(name + "=")).findFirst().orElseThrow();
    }

    @Nested
    @DisplayName("로그인")
    class Login {

        @Test
        @DisplayName("로그인하면 보안 속성을 가진 Access와 Refresh 쿠키를 받는다")
        void issuesBothCookies() throws Exception {
            // given
            String email = signup();

            // when
            MockHttpServletResponse response = mockMvc.perform(post("/login").with(csrf())
                            .param("email", email)
                            .param("password", PASSWORD))
                    .andReturn().getResponse();

            // then
            assertThat(setCookie(response, ACCESS)).contains("HttpOnly", "SameSite=Lax", "Max-Age=900");
            assertThat(setCookie(response, REFRESH)).contains("HttpOnly", "SameSite=Strict", "Path=/api/auth");
        }

        @Test
        @DisplayName("Access 쿠키만으로 보호된 API에 접근한다")
        void accessTokenAuthenticates() throws Exception {
            // given
            Tokens tokens = login(signup());

            // when
            int status = meStatus(tokens.access());

            // then
            assertThat(status).isEqualTo(200);
        }

        @Test
        @DisplayName("Refresh 토큰은 Access 쿠키로 쓸 수 없다")
        void refreshTokenCannotAuthenticate() throws Exception {
            // given
            Tokens tokens = login(signup());

            // when
            int status = meStatus(tokens.refresh());

            // then
            assertThat(status).isEqualTo(401);
        }

    }

    @Nested
    @DisplayName("재발급")
    class Refresh {

        @Test
        @DisplayName("Refresh 토큰으로 새 Access와 Refresh 쿠키를 받고 새 Access로 접근한다")
        void rotatesTokens() throws Exception {
            // given
            Tokens tokens = login(signup());

            // when
            MockHttpServletResponse response = refresh(tokens.refresh());

            // then
            assertThat(response.getStatus()).isEqualTo(204);
            Tokens rotated = tokensFrom(response);
            assertThat(rotated.refresh()).isNotEqualTo(tokens.refresh());
            assertThat(meStatus(rotated.access())).isEqualTo(200);
        }

        @Test
        @DisplayName("방금 회전된 토큰을 다시 보내면 409이고 쿠키를 바꾸지 않는다")
        void replayWithinGraceKeepsCookies() throws Exception {
            // given
            Tokens tokens = login(signup());
            Tokens rotated = tokensFrom(refresh(tokens.refresh()));

            // when
            MockHttpServletResponse replay = refresh(tokens.refresh());

            // then
            assertThat(replay.getStatus()).isEqualTo(409);
            assertThat(replay.getHeaders(HttpHeaders.SET_COOKIE)).isEmpty();
            assertThat(refresh(rotated.refresh()).getStatus()).isEqualTo(204);
        }

        @Test
        @DisplayName("과거 토큰을 다시 보내면 401과 쿠키 삭제로 응답하고 현재 토큰도 거부한다")
        void reuseRevokesSession() throws Exception {
            // given
            Tokens first = login(signup());
            Tokens second = tokensFrom(refresh(first.refresh()));
            Tokens third = tokensFrom(refresh(second.refresh()));

            // when
            MockHttpServletResponse reuse = refresh(first.refresh());

            // then
            assertThat(reuse.getStatus()).isEqualTo(401);
            assertThat(setCookie(reuse, REFRESH)).contains("Max-Age=0");
            assertThat(refresh(third.refresh()).getStatus()).isEqualTo(401);
        }

        @Test
        @ExtendWith(OutputCaptureExtension.class)
        @DisplayName("과거 토큰을 다시 보내면 REFRESH_REJECTED로 기록한다")
        void reuseIsRecorded(CapturedOutput output) throws Exception {
            // given
            Tokens first = login(signup());
            Tokens second = tokensFrom(refresh(first.refresh()));
            refresh(second.refresh());

            // when
            refresh(first.refresh());

            // then
            assertThat(output).contains(
                    "SecurityError code=REFRESH_REJECTED status=401 method=POST path=/api/auth/refresh");
        }

        @Test
        @DisplayName("Refresh 쿠키가 없으면 401이다")
        void missingCookieRejected() throws Exception {
            // when
            int status = mockMvc.perform(post("/api/auth/refresh").with(csrf())).andReturn().getResponse().getStatus();

            // then
            assertThat(status).isEqualTo(401);
        }

        @Test
        @DisplayName("Access 토큰을 Refresh 쿠키로 보내면 401이다")
        void accessTokenCannotRefresh() throws Exception {
            // given
            Tokens tokens = login(signup());

            // when
            int status = refresh(tokens.access()).getStatus();

            // then
            assertThat(status).isEqualTo(401);
        }

        @Test
        @DisplayName("사용자가 삭제되면 Refresh 토큰으로 재발급할 수 없다")
        void deletedUserCannotRefresh() throws Exception {
            // given
            String email = signup();
            Tokens tokens = login(email);
            userRepository.delete(userRepository.findByEmail(email).orElseThrow());

            // when
            int status = refresh(tokens.refresh()).getStatus();

            // then
            assertThat(status).isEqualTo(401);
        }
    }

    @Nested
    @DisplayName("로그아웃")
    class Logout {

        @Test
        @DisplayName("한 기기에서 로그아웃하면 그 기기만 재발급이 막히고 다른 기기는 유지된다")
        void logoutKeepsOtherDevice() throws Exception {
            // given
            String email = signup();
            Tokens deviceA = login(email);
            Tokens deviceB = login(email);

            // when
            MockHttpServletResponse response = mockMvc.perform(post("/api/auth/logout").with(csrf())
                            .cookie(new Cookie(REFRESH, deviceA.refresh())))
                    .andReturn().getResponse();

            // then
            assertThat(response.getStatus()).isEqualTo(204);
            assertThat(setCookie(response, ACCESS)).contains("Max-Age=0");
            assertThat(setCookie(response, REFRESH)).contains("Max-Age=0");
            assertThat(refresh(deviceA.refresh()).getStatus()).isEqualTo(401);
            assertThat(refresh(deviceB.refresh()).getStatus()).isEqualTo(204);
        }

        @Test
        @DisplayName("Access 토큰 없이도 로그아웃할 수 있다")
        void logoutWithoutAccessToken() throws Exception {
            // when
            int status = mockMvc.perform(post("/api/auth/logout").with(csrf())).andReturn().getResponse().getStatus();

            // then
            assertThat(status).isEqualTo(204);
        }

        @Test
        @DisplayName("로그아웃 전에 복사한 Access 토큰은 만료 전까지 유효하다 (설계상 한계)")
        void copiedAccessTokenRemainsValidUntilExpiry() throws Exception {
            // given
            Tokens tokens = login(signup());

            // when
            mockMvc.perform(post("/api/auth/logout").with(csrf()).cookie(new Cookie(REFRESH, tokens.refresh())));

            // then
            assertThat(meStatus(tokens.access())).isEqualTo(200);
        }
    }

    @Nested
    @DisplayName("무상태 인증")
    class Stateless {

        @Test
        @DisplayName("로그인해도 서버 세션과 JSESSIONID를 만들지 않는다")
        void loginCreatesNoSession() throws Exception {
            // given
            String email = signup();

            // when
            var result = mockMvc.perform(post("/login").with(csrf())
                            .param("email", email)
                            .param("password", PASSWORD))
                    .andReturn();

            // then
            assertThat(result.getRequest().getSession(false)).isNull();
            assertThat(result.getResponse().getCookie("JSESSIONID")).isNull();
        }

        @Test
        @DisplayName("이전 방식의 세션에 인증 정보가 있어도 토큰이 없으면 401이다")
        void legacySessionCannotAuthenticate() throws Exception {
            // given
            UserDetails principal = UserDetails.fromClaims(1L, Role.USER);
            SecurityContext context = new SecurityContextImpl(new UsernamePasswordAuthenticationToken(
                    principal, null, principal.getAuthorities()));
            MockHttpSession legacySession = new MockHttpSession();
            legacySession.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);

            // when
            int status = mockMvc.perform(get("/api/auth/me").session(legacySession))
                    .andReturn().getResponse().getStatus();

            // then
            assertThat(status).isEqualTo(401);
        }

        @Test
        @DisplayName("로그인에 실패하면 세션 없이 오류 표시와 함께 로그인 화면으로 돌아간다")
        void failedLoginShowsError() throws Exception {
            // given
            String email = signup();

            // when
            var failed = mockMvc.perform(post("/login").with(csrf())
                            .param("email", email)
                            .param("password", "wrong-password"))
                    .andReturn();
            String page = mockMvc.perform(get("/login").param("error", ""))
                    .andReturn().getResponse().getContentAsString();

            // then
            assertThat(failed.getResponse().getRedirectedUrl()).isEqualTo("/login?error");
            assertThat(failed.getRequest().getSession(false)).isNull();
            assertThat(page).contains("invalid email or password");
        }

        @Test
        @ExtendWith(OutputCaptureExtension.class)
        @DisplayName("로그인에 실패하면 이메일 없이 계정 해시와 함께 LOGIN_FAILED로 기록한다")
        void failedLoginIsRecorded(CapturedOutput output) throws Exception {
            // given
            String email = signup();

            // when
            mockMvc.perform(post("/login").with(csrf())
                    .param("email", email)
                    .param("password", "wrong-password"));

            // then
            assertThat(output)
                    .contains("SecurityError code=LOGIN_FAILED status=302 method=POST path=/login account="
                            + LoginAttemptLimiter.accountFingerprint(email))
                    .doesNotContain(email);
        }
    }

    @Nested
    @DisplayName("화면 HTML 접근")
    class PageShell {

        @Test
        @DisplayName("Access 토큰이 없어도 워크스페이스 선택 화면의 HTML을 받는다")
        void workspaceSelectIsPublic() throws Exception {
            // when
            int status = mockMvc.perform(get("/workspace/select")).andReturn().getResponse().getStatus();

            // then
            assertThat(status).isEqualTo(200);
        }

        @Test
        @DisplayName("로그인하지 않아도 문법 튜토리얼 화면의 HTML을 받는다")
        void tutorialIsPublic() throws Exception {
            // when
            int status = mockMvc.perform(get("/tutorial")).andReturn().getResponse().getStatus();

            // then
            assertThat(status).isEqualTo(200);
        }

        @Test
        @DisplayName("Access 토큰이 없어도 편집기 화면의 HTML을 받는다")
        void editorIsPublic() throws Exception {
            // when
            int status = mockMvc.perform(get("/index")).andReturn().getResponse().getStatus();

            // then
            assertThat(status).isEqualTo(200);
        }

        @Test
        @DisplayName("화면이 공개여도 Access 토큰 없는 데이터 API는 401이다")
        void dataApiStaysProtected() throws Exception {
            // when
            int status = mockMvc.perform(get("/api/workspaces")).andReturn().getResponse().getStatus();

            // then
            assertThat(status).isEqualTo(401);
        }
    }
}
