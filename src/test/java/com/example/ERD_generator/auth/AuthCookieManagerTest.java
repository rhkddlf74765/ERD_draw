package com.example.ERD_generator.auth;

import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

@UnitTest
@DisplayName("인증 쿠키")
class AuthCookieManagerTest {

    @Test
    @DisplayName("발급한 쿠키는 HttpOnly, Secure, SameSite=Lax 속성을 가진다")
    void issuedCookieHasSecurityAttributes() {
        // given
        MockHttpServletResponse response = new MockHttpServletResponse();

        // when
        new AuthCookieManager(true).issue(response, "jwt-token");

        // then
        assertThat(response.getHeader(HttpHeaders.SET_COOKIE))
                .contains("AUTH_TOKEN=jwt-token", "HttpOnly", "Secure", "SameSite=Lax");
    }

    @Test
    @DisplayName("쿠키를 삭제할 때도 같은 보안 속성으로 유지 시간을 0으로 보낸다")
    void expiredCookieKeepsSecurityAttributes() {
        // given
        MockHttpServletResponse response = new MockHttpServletResponse();

        // when
        new AuthCookieManager(true).expire(response);

        // then
        assertThat(response.getHeader(HttpHeaders.SET_COOKIE))
                .contains("Max-Age=0", "HttpOnly", "Secure", "SameSite=Lax");
    }
}
