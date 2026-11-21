package com.example.ERD_generator.auth;

import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class AuthCookieManager {

    private static final String AUTH_COOKIE_NAME = "AUTH_TOKEN";
    private static final Duration AUTH_COOKIE_MAX_AGE = Duration.ofDays(1);

    private final boolean secure;

    /**
     * 인증 쿠키의 보안 속성을 설정한다.
     * 설정이 없으면 Secure를 켜서, 설정 누락이 평문 전송으로 이어지지 않게 한다.
     *
     * @param secure HTTPS 요청에만 쿠키를 보낼지 여부
     */
    public AuthCookieManager(@Value("${app.auth.cookie-secure:true}") boolean secure) {
        this.secure = secure;
    }

    /**
     * 로그인 토큰을 인증 쿠키로 발급한다.
     *
     * @param response 쿠키를 담을 응답
     * @param token    JWT
     */
    public void issue(HttpServletResponse response, String token) {
        write(response, token, AUTH_COOKIE_MAX_AGE);
    }

    /**
     * 브라우저의 인증 쿠키를 삭제한다.
     *
     * @param response 쿠키 삭제 지시를 담을 응답
     */
    public void expire(HttpServletResponse response) {
        write(response, "", Duration.ZERO);
    }

    /**
     * 발급과 삭제가 같은 속성을 쓰도록 쿠키를 한 곳에서 만든다.
     *
     * @param response 쿠키를 담을 응답
     * @param value    쿠키 값
     * @param maxAge   유지 시간. 0이면 삭제
     */
    private void write(HttpServletResponse response, String value, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from(AUTH_COOKIE_NAME, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
