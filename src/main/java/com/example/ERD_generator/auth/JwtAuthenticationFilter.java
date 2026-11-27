package com.example.ERD_generator.auth;

import com.example.ERD_generator.user.UserDetails;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String AUTH_COOKIE_NAME = "AUTH_TOKEN";

    /** 검증에 실패한 토큰의 상태(EXPIRED, INVALID)를 담는 요청 속성. {@link SecurityErrorHandler}가 기록 여부를 정할 때 읽는다 */
    static final String TOKEN_FAILURE_ATTRIBUTE = JwtAuthenticationFilter.class.getName() + ".tokenFailure";

    private final JwtProvider jwtProvider;

    /**
     * Access 토큰이 유효하면 요청을 인증한다. 토큰 값만 검증하고 DB를 조회하지 않는다.
     * 토큰이 없거나 유효하지 않으면 인증 없이 다음 필터로 넘겨, 보호된 경로에서 401이 되게 한다.
     * 검증에 실패했으면 실패 이유를 요청 속성에 남긴다. 응답은 같고, 로그에 남길지만 달라진다.
     *
     * @param request     요청
     * @param response    응답
     * @param filterChain 다음 필터
     * @throws ServletException 다음 필터 처리에 실패한 경우
     * @throws IOException      입출력에 실패한 경우
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String token = resolveToken(request);

        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            AccessTokenVerification verification = jwtProvider.verifyAccessToken(token);

            if (verification.status() == AccessTokenVerification.Status.VALID) {
                authenticate(request, verification.claims());
            } else {
                request.setAttribute(TOKEN_FAILURE_ATTRIBUTE, verification.status());
            }
        }

        filterChain.doFilter(request, response);
    }

    /**
     * 토큰의 값으로 인증 정보를 만들어 보안 컨텍스트에 넣는다.
     *
     * @param request 인증 상세 정보를 얻을 요청
     * @param claims  검증된 토큰 값
     */
    private void authenticate(HttpServletRequest request, AccessTokenClaims claims) {
        UserDetails userDetails = UserDetails.fromClaims(claims.userId(), claims.role());
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    /**
     * 요청 쿠키에서 Access 토큰을 찾는다.
     *
     * @param request 요청
     * @return 토큰 값, 없으면 null
     */
    private String resolveToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }

        for (Cookie cookie : cookies) {
            if (AUTH_COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
