package com.example.ERD_generator.auth;

import com.example.ERD_generator.auth.session.RefreshToken;
import com.example.ERD_generator.support.UnitTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@UnitTest
@DisplayName("인증 쿠키")
class AuthCookieManagerTest {

    private static final long FIFTEEN_MINUTES_MILLIS = 900_000;

    private final AuthCookieManager manager =
            new AuthCookieManager(true, FIFTEEN_MINUTES_MILLIS, Duration.ofDays(30));

    private String setCookieStartingWith(MockHttpServletResponse response, String prefix) {
        List<String> headers = response.getHeaders(HttpHeaders.SET_COOKIE);
        return headers.stream().filter(header -> header.startsWith(prefix)).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("Access 쿠키는 HttpOnly, Secure, SameSite=Lax이고 15분 유지되며 모든 경로로 전송된다")
    void accessCookieHasSecurityAttributes() {
        // given
        MockHttpServletResponse response = new MockHttpServletResponse();

        // when
        manager.issue(response, "access-token", "refresh-token");

        // then
        assertThat(setCookieStartingWith(response, "AUTH_TOKEN="))
                .contains("AUTH_TOKEN=access-token", "Path=/;", "Max-Age=900", "HttpOnly", "Secure", "SameSite=Lax");
    }

    @Test
    @DisplayName("Refresh 쿠키는 HttpOnly, Secure, SameSite=Strict이고 인증 API 경로로만 전송된다")
    void refreshCookieHasSecurityAttributes() {
        // given
        MockHttpServletResponse response = new MockHttpServletResponse();

        // when
        manager.issue(response, "access-token", "refresh-token");

        // then
        assertThat(setCookieStartingWith(response, "REFRESH_TOKEN="))
                .contains("REFRESH_TOKEN=refresh-token", "Path=/api/auth", "HttpOnly", "Secure", "SameSite=Strict");
    }

    @Test
    @DisplayName("쿠키를 삭제할 때 두 쿠키 모두 발급 때와 같은 경로와 보안 속성으로 유지 시간을 0으로 보낸다")
    void expiredCookiesKeepAttributes() {
        // given
        MockHttpServletResponse response = new MockHttpServletResponse();

        // when
        manager.expire(response);

        // then
        assertThat(setCookieStartingWith(response, "AUTH_TOKEN="))
                .contains("Max-Age=0", "Path=/;", "HttpOnly", "Secure", "SameSite=Lax");
        assertThat(setCookieStartingWith(response, "REFRESH_TOKEN="))
                .contains("Max-Age=0", "Path=/api/auth", "HttpOnly", "Secure", "SameSite=Strict");
    }

    @Test
    @DisplayName("요청의 올바른 Refresh 쿠키를 토큰으로 읽는다")
    void readsRefreshToken() {
        // given
        RefreshToken token = RefreshToken.generate();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("REFRESH_TOKEN", token.value()));

        // when & then
        assertThat(manager.readRefreshToken(request)).get()
                .extracting(RefreshToken::value).isEqualTo(token.value());
    }

    @Test
    @DisplayName("형식이 틀린 Refresh 쿠키는 읽지 않는다")
    void ignoresMalformedRefreshToken() {
        // given
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("REFRESH_TOKEN", "malformed"));

        // when & then
        assertThat(manager.readRefreshToken(request)).isEmpty();
    }
}
