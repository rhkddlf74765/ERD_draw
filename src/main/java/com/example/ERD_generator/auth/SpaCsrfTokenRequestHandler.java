package com.example.ERD_generator.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.function.Supplier;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.util.StringUtils;

/**
 * JS 요청과 서버가 그린 폼을 함께 지원하는 CSRF 토큰 처리기.
 * JS는 쿠키의 원본 토큰을 헤더로 보내고, 폼에는 응답마다 값이 달라지도록 가린(XOR) 토큰을 넣는다.
 * Spring Security 공식 문서의 단일 페이지 앱 설정과 같은 방식이다.
 */
final class SpaCsrfTokenRequestHandler implements CsrfTokenRequestHandler {

    private final CsrfTokenRequestHandler plain = new CsrfTokenRequestAttributeHandler();
    private final CsrfTokenRequestHandler xor = new XorCsrfTokenRequestAttributeHandler();

    /**
     * 폼에 넣을 가린 토큰을 요청 속성에 두고, 토큰을 바로 읽어 쿠키가 없으면 이번 응답에서 발급되게 한다.
     * 읽지 않으면 토큰이 지연 생성되어 첫 POST가 쿠키 없이 403이 된다.
     *
     * @param request   요청
     * @param response  쿠키를 담을 응답
     * @param csrfToken 지연 생성되는 토큰
     */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, Supplier<CsrfToken> csrfToken) {
        xor.handle(request, response, csrfToken);
        csrfToken.get();
    }

    /**
     * 요청에서 비교할 토큰 값을 읽는다. 헤더가 있으면 원본 값으로, 없으면 폼의 가린 값으로 본다.
     *
     * @param request   요청
     * @param csrfToken 쿠키에 저장된 토큰
     * @return 비교할 토큰 값, 없으면 null
     */
    @Override
    public String resolveCsrfTokenValue(HttpServletRequest request, CsrfToken csrfToken) {
        if (StringUtils.hasText(request.getHeader(csrfToken.getHeaderName()))) {
            return plain.resolveCsrfTokenValue(request, csrfToken);
        }
        return xor.resolveCsrfTokenValue(request, csrfToken);
    }
}
