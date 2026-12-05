package com.example.ERD_generator.auth;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;

/**
 * 보안 필터에서 끝나는 요청(인증 실패, 접근 거부, CSRF 거부, 다른 출처 차단)의 응답과 로그를 한곳에서 맡는다.
 * 이 요청들은 컨트롤러에 닿지 않아 {@code GlobalExceptionHandler}를 거치지 않으므로, 따로 모으지 않으면 로그가 남지 않는다.
 * 로그인 실패와 Refresh 거부처럼 컨트롤러가 직접 응답하는 보안 오류도 같은 형식으로 남기도록 기록 메서드를 연다.
 * 로그에는 메서드와 경로만 남기고 쿼리 문자열, 쿠키, 토큰, 본문은 남기지 않는다.
 */
@Slf4j
@Component
public class SecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private static final String API_PATH_PREFIX = "/api/";
    private static final String LOGIN_PAGE = "/login";
    private static final String CROSS_SITE_BLOCKED_BODY = "{\"message\":\"Cross-site request blocked\"}";

    private final AccessDeniedHandler defaultAccessDeniedHandler = new AccessDeniedHandlerImpl();

    /**
     * 인증이 필요한 요청에 인증 정보가 없을 때 응답한다.
     * API 요청은 401을 받아야 프론트가 토큰을 재발급할 수 있고, 화면 요청은 로그인 화면으로 보낸다.
     * 화면 요청은 요청한 경로를 {@code returnTo}로 붙여, 로그인 뒤 그 화면으로 돌아오게 한다.
     * 위조·깨진 토큰일 때만 기록한다. 토큰 만료와 토큰 없음(로그인 전 확인 등)은 정상 흐름이라,
     * 모두 남기면 로그가 정상 요청으로 가득 차 위조 시도가 묻힌다.
     *
     * @param request       인증에 실패한 요청
     * @param response      401 또는 redirect를 담을 응답
     * @param authException 인증 실패 원인
     * @throws IOException 응답 쓰기에 실패한 경우
     */
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        if (request.getRequestURI().startsWith(API_PATH_PREFIX)) {
            recordIfInvalidToken(HttpServletResponse.SC_UNAUTHORIZED, request);
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        recordIfInvalidToken(HttpServletResponse.SC_FOUND, request);
        response.sendRedirect(LOGIN_PAGE + "?returnTo=" + ReturnPath.of(requestedPath(request)).encoded());
    }

    /**
     * 요청한 경로를 쿼리까지 포함해 돌려준다.
     *
     * @param request 요청
     * @return 쿼리가 있으면 {@code 경로?쿼리}, 없으면 경로
     */
    private String requestedPath(HttpServletRequest request) {
        String query = request.getQueryString();
        if (query == null) {
            return request.getRequestURI();
        }
        return request.getRequestURI() + "?" + query;
    }

    /**
     * JWT 필터가 남긴 실패 이유가 위조·깨진 토큰이면 기록한다.
     *
     * @param status  응답 상태 코드
     * @param request 인증에 실패한 요청
     */
    private void recordIfInvalidToken(int status, HttpServletRequest request) {
        Object failure = request.getAttribute(JwtAuthenticationFilter.TOKEN_FAILURE_ATTRIBUTE);

        if (failure == AccessTokenVerification.Status.INVALID) {
            record(SecurityErrorCode.TOKEN_INVALID, status, request);
        }
    }

    /**
     * 접근이 거부된 요청에 403으로 응답한다. CSRF 토큰 검사 실패도 이 경로로 들어온다.
     * 응답은 Spring Security 기본 처리기에 맡겨 바뀌기 전과 같게 유지한다.
     *
     * @param request               거부된 요청
     * @param response              403을 담을 응답
     * @param accessDeniedException 거부 원인. {@link CsrfException}이면 CSRF 거부로 기록한다
     * @throws IOException      응답 쓰기에 실패한 경우
     * @throws ServletException 기본 처리기가 실패한 경우
     */
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException, ServletException {
        record(accessDeniedCodeOf(accessDeniedException), HttpServletResponse.SC_FORBIDDEN, request);
        defaultAccessDeniedHandler.handle(request, response, accessDeniedException);
    }

    /**
     * 다른 출처에서 시작된 쓰기 요청을 403으로 차단한다.
     * sendError는 /error로 다시 디스패치되어 POST에서 401로 바뀔 수 있으므로 응답을 직접 쓴다.
     *
     * @param request  차단한 요청
     * @param response 403과 JSON 메시지를 담을 응답
     * @throws IOException 응답 쓰기에 실패한 경우
     */
    public void rejectCrossSite(HttpServletRequest request, HttpServletResponse response) throws IOException {
        record(SecurityErrorCode.CROSS_SITE_BLOCKED, HttpServletResponse.SC_FORBIDDEN, request);
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(CROSS_SITE_BLOCKED_BODY);
    }

    /**
     * 컨트롤러가 직접 응답하는 보안 오류(Refresh 거부 등)를 같은 형식으로 기록한다.
     *
     * @param code    오류 코드
     * @param status  응답 상태 코드
     * @param request 오류가 난 요청
     */
    public void record(SecurityErrorCode code, int status, HttpServletRequest request) {
        write(code, status, request, "");
    }

    /**
     * 로그인 실패·제한·장애를 계정 식별값과 함께 기록한다.
     * 이메일 원문 대신 {@link LoginAttemptLimiter#accountFingerprint(String)}를 남겨, 같은 계정에 대한 반복 시도를 셀 수 있게 한다.
     *
     * @param code    오류 코드
     * @param status  응답 상태 코드
     * @param request 로그인 요청
     * @param email   제출된 이메일
     */
    public void recordLoginFailure(SecurityErrorCode code, int status, HttpServletRequest request, String email) {
        write(code, status, request, " account=" + LoginAttemptLimiter.accountFingerprint(email));
    }

    /**
     * 접근 거부 원인에 맞는 코드를 고른다.
     *
     * @param accessDeniedException 거부 원인
     * @return CSRF 검사 실패면 {@link SecurityErrorCode#CSRF_REJECTED}, 아니면 {@link SecurityErrorCode#ACCESS_DENIED}
     */
    private SecurityErrorCode accessDeniedCodeOf(AccessDeniedException accessDeniedException) {
        if (accessDeniedException instanceof CsrfException) {
            return SecurityErrorCode.CSRF_REJECTED;
        }
        return SecurityErrorCode.ACCESS_DENIED;
    }

    /**
     * 보안 오류 한 건을 고정 형식의 한 줄로 남긴다.
     * 경로는 {@link HttpServletRequest#getRequestURI()}라 쿼리 문자열이 들어가지 않는다.
     * 인증 저장소 장애는 공격이 아니라 장애이므로 ERROR로, 나머지는 WARN으로 남긴다.
     *
     * @param code    오류 코드
     * @param status  응답 상태 코드
     * @param request 오류가 난 요청
     * @param suffix  줄 끝에 붙일 추가 항목(예: {@code " account=1a2b3c4d"}). 없으면 빈 문자열
     */
    private void write(SecurityErrorCode code, int status, HttpServletRequest request, String suffix) {
        if (code == SecurityErrorCode.AUTH_STORE_UNAVAILABLE) {
            log.error("SecurityError code={} status={} method={} path={}{}",
                    code, status, request.getMethod(), request.getRequestURI(), suffix);
            return;
        }

        log.warn("SecurityError code={} status={} method={} path={}{}",
                code, status, request.getMethod(), request.getRequestURI(), suffix);
    }
}
