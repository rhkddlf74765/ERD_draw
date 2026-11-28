package com.example.ERD_generator.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class CrossSiteRequestFilter extends OncePerRequestFilter {

    private static final String FETCH_SITE_HEADER = "Sec-Fetch-Site";
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");
    private static final Set<String> ALLOWED_FETCH_SITES = Set.of("same-origin", "none");

    private final SecurityErrorHandler securityErrorHandler;

    /**
     * 다른 출처에서 시작된 쓰기 요청을 인증 전에 403으로 차단한다. 응답과 로그는 {@link SecurityErrorHandler}가 맡는다.
     * SameSite 쿠키가 막지 못하는 로그인 CSRF와 같은 사이트의 다른 서브도메인 요청까지 막기 위한 필터다.
     * 헤더가 없는 요청(curl, 오래된 브라우저)은 통과시키며, 이때는 SameSite 쿠키가 방어를 맡는다.
     *
     * @param request     검사할 요청
     * @param response    차단 시 403을 담을 응답
     * @param filterChain 다음 필터
     * @throws ServletException 다음 필터 처리에 실패한 경우
     * @throws IOException      응답 쓰기에 실패한 경우
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (isBlockedCrossSiteWrite(request)) {
            securityErrorHandler.rejectCrossSite(request, response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    /**
     * 요청이 다른 출처에서 시작된 쓰기 요청인지 판단한다.
     *
     * @param request 검사할 요청
     * @return 안전하지 않은 메서드이고 Sec-Fetch-Site가 허용 값이 아니면 true
     */
    private boolean isBlockedCrossSiteWrite(HttpServletRequest request) {
        if (SAFE_METHODS.contains(request.getMethod())) {
            return false;
        }

        String fetchSite = request.getHeader(FETCH_SITE_HEADER);
        return fetchSite != null && !ALLOWED_FETCH_SITES.contains(fetchSite);
    }
}
