package com.example.ERD_generator.auth;

import com.example.ERD_generator.auth.session.RefreshToken;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class AuthCookieManager {

    private static final String ACCESS_COOKIE_NAME = "AUTH_TOKEN";
    private static final String ACCESS_COOKIE_PATH = "/";
    private static final String ACCESS_SAME_SITE = "Lax";

    private static final String REFRESH_COOKIE_NAME = "REFRESH_TOKEN";
    private static final String REFRESH_COOKIE_PATH = "/api/auth";
    private static final String REFRESH_SAME_SITE = "Strict";

    private final boolean secure;
    private final Duration accessMaxAge;
    private final Duration refreshMaxAge;

    /**
     * 인증 쿠키의 보안 속성과 유지 시간을 설정한다.
     * 설정이 없으면 Secure를 켜서, 설정 누락이 평문 전송으로 이어지지 않게 한다.
     *
     * @param secure             HTTPS 요청에만 쿠키를 보낼지 여부
     * @param accessMaxAgeMillis Access 쿠키 유지 시간(밀리초). 토큰 수명과 같게 둔다
     * @param refreshMaxAge      Refresh 쿠키 유지 시간. 세션의 절대 만료와 같게 두며, 실제 만료는 서버가 판단한다
     */
    public AuthCookieManager(
            @Value("${app.auth.cookie-secure:true}") boolean secure,
            @Value("${app.auth.jwt-expiration-millis:900000}") long accessMaxAgeMillis,
            @Value("${app.auth.refresh.absolute-ttl:30d}") Duration refreshMaxAge
    ) {
        this.secure = secure;
        this.accessMaxAge = Duration.ofMillis(accessMaxAgeMillis);
        this.refreshMaxAge = refreshMaxAge;
    }

    /**
     * Access와 Refresh 토큰을 쿠키로 발급한다.
     * Refresh 쿠키는 인증 API 경로로만 전송되고 다른 사이트에서 시작한 요청에는 붙지 않는다.
     *
     * @param response     쿠키를 담을 응답
     * @param accessToken  Access JWT
     * @param refreshToken Refresh 토큰 원문
     */
    public void issue(HttpServletResponse response, String accessToken, String refreshToken) {
        writeAccess(response, accessToken, accessMaxAge);
        writeRefresh(response, refreshToken, refreshMaxAge);
    }

    /**
     * 브라우저의 Access와 Refresh 쿠키를 삭제한다.
     *
     * @param response 쿠키 삭제 지시를 담을 응답
     */
    public void expire(HttpServletResponse response) {
        writeAccess(response, "", Duration.ZERO);
        writeRefresh(response, "", Duration.ZERO);
    }

    /**
     * 요청 쿠키에서 Refresh 토큰을 읽는다.
     *
     * @param request 요청
     * @return 형식이 올바른 토큰, 없거나 형식이 틀리면 빈 값
     */
    public Optional<RefreshToken> readRefreshToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }

        for (Cookie cookie : cookies) {
            if (REFRESH_COOKIE_NAME.equals(cookie.getName())) {
                return RefreshToken.parse(cookie.getValue());
            }
        }
        return Optional.empty();
    }

    /**
     * Access 쿠키를 쓴다. 발급과 삭제가 같은 속성을 쓰도록 한 곳에서 만든다.
     *
     * @param response 쿠키를 담을 응답
     * @param value    쿠키 값
     * @param maxAge   유지 시간. 0이면 삭제
     */
    private void writeAccess(HttpServletResponse response, String value, Duration maxAge) {
        write(response, ResponseCookie.from(ACCESS_COOKIE_NAME, value)
                .sameSite(ACCESS_SAME_SITE)
                .path(ACCESS_COOKIE_PATH)
                .maxAge(maxAge));
    }

    /**
     * Refresh 쿠키를 쓴다. 삭제할 때도 Path가 같아야 브라우저가 지운다.
     *
     * @param response 쿠키를 담을 응답
     * @param value    쿠키 값
     * @param maxAge   유지 시간. 0이면 삭제
     */
    private void writeRefresh(HttpServletResponse response, String value, Duration maxAge) {
        write(response, ResponseCookie.from(REFRESH_COOKIE_NAME, value)
                .sameSite(REFRESH_SAME_SITE)
                .path(REFRESH_COOKIE_PATH)
                .maxAge(maxAge));
    }

    /**
     * 공통 보안 속성을 붙여 응답 헤더에 쿠키를 추가한다.
     *
     * @param response 쿠키를 담을 응답
     * @param builder  이름, 값, 경로, 유지 시간이 정해진 쿠키 빌더
     */
    private void write(HttpServletResponse response, ResponseCookie.ResponseCookieBuilder builder) {
        ResponseCookie cookie = builder
                .httpOnly(true)
                .secure(secure)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
