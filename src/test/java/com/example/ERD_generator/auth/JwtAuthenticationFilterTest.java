package com.example.ERD_generator.auth;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.UserDetails;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;

@UnitTest
@DisplayName("JWT 인증 필터")
class JwtAuthenticationFilterTest {

    private static final String SECRET = "test-only-jwt-signing-key-not-for-production";

    private final JwtProvider jwtProvider = new JwtProvider(SECRET, 60_000);
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtProvider);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private MockFilterChain runFilter(MockHttpServletRequest request) throws Exception {
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        return chain;
    }

    @Test
    @DisplayName("유효한 토큰이면 DB 조회 없이 토큰의 ID와 역할로 인증한다")
    void authenticatesFromTokenOnly() throws Exception {
        // given
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("AUTH_TOKEN", jwtProvider.createAccessToken(7L, Role.ADMIN)));

        // when
        runFilter(request);

        // then
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UserDetails principal = (UserDetails) authentication.getPrincipal();
        assertThat(principal.getId()).isEqualTo(7L);
        assertThat(authentication.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
    }

    @Test
    @DisplayName("유효하지 않은 토큰이면 인증하지 않고 요청을 다음 필터로 넘긴다")
    void passesWithoutAuthenticationForInvalidToken() throws Exception {
        // given
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("AUTH_TOKEN", "not-a-jwt"));

        // when
        MockFilterChain chain = runFilter(request);

        // then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    @DisplayName("깨진 토큰이면 실패 이유 INVALID를 요청에 남긴다")
    void marksInvalidToken() throws Exception {
        // given
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("AUTH_TOKEN", "not-a-jwt"));

        // when
        runFilter(request);

        // then
        assertThat(request.getAttribute(JwtAuthenticationFilter.TOKEN_FAILURE_ATTRIBUTE))
                .isEqualTo(AccessTokenVerification.Status.INVALID);
    }

    @Test
    @DisplayName("만료된 토큰이면 실패 이유 EXPIRED를 요청에 남긴다")
    void marksExpiredToken() throws Exception {
        // given
        String expiredToken = new JwtProvider(SECRET, -60_000).createAccessToken(7L, Role.USER);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("AUTH_TOKEN", expiredToken));

        // when
        runFilter(request);

        // then
        assertThat(request.getAttribute(JwtAuthenticationFilter.TOKEN_FAILURE_ATTRIBUTE))
                .isEqualTo(AccessTokenVerification.Status.EXPIRED);
    }

    @Test
    @DisplayName("쿠키가 없으면 인증하지 않고 요청을 다음 필터로 넘긴다")
    void passesWithoutCookie() throws Exception {
        // given
        MockHttpServletRequest request = new MockHttpServletRequest();

        // when
        MockFilterChain chain = runFilter(request);

        // then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(chain.getRequest()).isNotNull();
    }
}
