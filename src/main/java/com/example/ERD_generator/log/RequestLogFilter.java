package com.example.ERD_generator.log;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.util.ContentCachingRequestWrapper;

/**
 * 요청마다 traceId를 발급하고, 요청이 끝나면 결과를 한 줄로 남긴다.
 * 보안 필터보다 먼저 돌아 보안 필터가 막은 요청(401, 403)에도 traceId와 결과 줄이 남는다.
 * 같은 요청의 다른 로그에도 traceId가 붙도록 MDC에 넣고, 사용자가 오류를 알릴 때 쓸 수 있게 응답 헤더에도 넣는다.
 *
 * 모든 요청에 남기는 것: traceId, 메서드, 경로 패턴(값 대신 {@code {workspaceId}} 같은 이름), 상태 코드, 처리 시간.
 * 실패한 요청을 처리한 메서드에 {@link LogBodyOnFailure}가 있으면 실제 주소와 요청 본문을 결과 줄에 덧붙인다.
 * 남기지 않는 것: 쿼리 문자열, 쿠키, 토큰, 그리고 {@link LogBodyOnFailure}가 없는 요청의 본문.
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLogFilter extends OncePerRequestFilter {

    public static final String TRACE_ID_KEY = "traceId";
    public static final String TRACE_ID_HEADER = "X-Trace-Id";

    /** 화면 파일과 그림. 요청 수가 많고 실패해도 기능에 영향이 적어 남기지 않는다 */
    private static final List<String> STATIC_PREFIXES =
            List.of("/dist/", "/public/", "/css/", "/js/", "/docs/images/", "/favicon");

    /** 경로 패턴을 찾지 못한 요청(보안 필터가 먼저 막았거나 없는 경로)의 패턴 자리 표시 */
    private static final String UNMATCHED = "UNMATCHED";

    /** 본문을 담아 둘 수 있는 경로. 로그인·가입·의견의 본문은 메모리에도 복사하지 않도록 범위를 좁힌다 */
    private static final String BODY_CANDIDATE_PREFIX = "/api/workspaces";

    /** 본문을 담아 둘 수 있는 쓰기 메서드 */
    private static final Set<String> BODY_CANDIDATE_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    /** 담아 둘 본문의 최대 바이트. 한글 한 글자는 3바이트라 {@link #MAX_BODY_CHARS}자를 넉넉히 담는다 */
    private static final int BODY_CACHE_LIMIT_BYTES = 8 * 1024;

    /** 로그에 남길 본문의 최대 글자 수. 줄 입력(255자)은 잘리지 않는다 */
    private static final int MAX_BODY_CHARS = 2000;

    /** 오류 화면으로 다시 디스패치될 때 같은 traceId를 되찾기 위해 요청에 남기는 속성 이름 */
    static final String TRACE_ID_ATTRIBUTE = RequestLogFilter.class.getName() + ".traceId";

    /**
     * traceId를 발급해 요청을 처리하고, 끝나면 결과 줄을 남긴 뒤 MDC를 비운다.
     * 처리 중 예외가 밖으로 나와도 결과 줄을 남긴다. 이때 상태 코드는 컨테이너가 정하기 전이라 500으로 남긴다.
     * 401·403 같은 오류 응답은 이 필터가 끝난 뒤 컨테이너가 {@code /error}로 다시 디스패치하므로, 그때는 결과 줄을 다시 쓰지 않고
     * 처음 발급한 traceId만 MDC에 되살려 오류 처리 중의 로그에도 같은 traceId가 붙게 한다.
     *
     * @param request     요청
     * @param response    응답
     * @param filterChain 다음 필터
     * @throws ServletException 다음 필터가 던진 경우
     * @throws IOException      다음 필터가 던진 경우
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (request.getDispatcherType() == DispatcherType.ERROR) {
            continueErrorDispatch(request, response, filterChain);
            return;
        }
        String traceId = newTraceId();
        request.setAttribute(TRACE_ID_ATTRIBUTE, traceId);
        MDC.put(TRACE_ID_KEY, traceId);
        response.setHeader(TRACE_ID_HEADER, traceId);
        HttpServletRequest target = wrapIfBodyCandidate(request);
        long startNanos = System.nanoTime();
        boolean failed = true;
        try {
            filterChain.doFilter(target, response);
            failed = false;
        } finally {
            int status = response.getStatus();
            if (failed) {
                status = HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
            }
            write(target, status, (System.nanoTime() - startNanos) / 1_000_000);
            MDC.remove(TRACE_ID_KEY);
        }
    }

    /**
     * 오류 화면 디스패치를 처음 요청의 traceId로 처리한다. 결과 줄은 처음 요청에서 이미 남겼으므로 쓰지 않는다.
     *
     * @param request     오류 디스패치 요청
     * @param response    응답
     * @param filterChain 다음 필터
     * @throws ServletException 다음 필터가 던진 경우
     * @throws IOException      다음 필터가 던진 경우
     */
    private void continueErrorDispatch(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Object traceId = request.getAttribute(TRACE_ID_ATTRIBUTE);
        if (traceId == null) {
            filterChain.doFilter(request, response);
            return;
        }
        MDC.put(TRACE_ID_KEY, traceId.toString());
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(TRACE_ID_KEY);
        }
    }

    /**
     * 오류 화면 디스패치에도 이 필터를 거치게 한다. 그래야 오류 처리 중의 로그에도 traceId가 붙는다.
     *
     * @return 항상 false
     */
    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return false;
    }

    /**
     * 화면 파일 요청은 거른다.
     *
     * @param request 요청
     * @return 화면 파일 요청이면 true
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return STATIC_PREFIXES.stream().anyMatch(path::startsWith);
    }

    /**
     * 작업 공간 아래 쓰기 요청이면 컨트롤러가 읽는 본문을 복사해 두는 래퍼로 감싼다.
     * 이 시점에는 어느 메서드가 처리할지 모르므로 경로와 메서드로만 고르고, 남길지는 요청이 끝난 뒤 정한다.
     *
     * @param request 요청
     * @return 본문 후보면 래퍼, 아니면 받은 요청 그대로
     */
    private HttpServletRequest wrapIfBodyCandidate(HttpServletRequest request) {
        boolean candidate = request.getRequestURI().startsWith(BODY_CANDIDATE_PREFIX)
                && BODY_CANDIDATE_METHODS.contains(request.getMethod());
        if (!candidate) {
            return request;
        }
        return new ContentCachingRequestWrapper(request, BODY_CACHE_LIMIT_BYTES);
    }

    /**
     * 요청 결과 한 줄을 남긴다. 5xx는 ERROR, 4xx는 WARN, 나머지는 INFO다.
     * 형식은 {@code Request method=GET route=/api/workspaces/{workspaceId} status=200 ms=12}로 고정해 셀 수 있게 한다.
     * 본문을 남기는 실패 요청은 끝에 {@code path=... body="..."}가 붙는다.
     *
     * @param request 요청
     * @param status  응답 상태 코드
     * @param elapsed 처리 시간(ms)
     */
    private void write(HttpServletRequest request, int status, long elapsed) {
        String method = request.getMethod();
        String route = routeOf(request);
        if (status >= 500) {
            log.error("Request method={} route={} status={} ms={}{}", method, route, status, elapsed,
                    failureDetail(request));
            return;
        }
        if (status >= 400) {
            log.warn("Request method={} route={} status={} ms={}{}", method, route, status, elapsed,
                    failureDetail(request));
            return;
        }
        log.info("Request method={} route={} status={} ms={}", method, route, status, elapsed);
    }

    /**
     * 실패한 요청의 실제 주소와 본문을 결과 줄에 붙일 형태로 만든다.
     * 처리한 메서드에 {@link LogBodyOnFailure}가 없거나, 보안 필터가 먼저 막아 본문을 읽지 않았으면 남기지 않는다.
     *
     * @param request 요청
     * @return {@code " path=... body=\"...\""}, 남기지 않으면 빈 문자열
     */
    private String failureDetail(HttpServletRequest request) {
        if (!(request instanceof ContentCachingRequestWrapper cached) || !bodyLoggingAllowed(request)) {
            return "";
        }
        byte[] content = cached.getContentAsByteArray();
        if (content.length == 0) {
            return "";
        }
        String body = new String(content, StandardCharsets.UTF_8);
        boolean cut = content.length >= BODY_CACHE_LIMIT_BYTES || body.length() > MAX_BODY_CHARS;
        if (body.length() > MAX_BODY_CHARS) {
            body = body.substring(0, MAX_BODY_CHARS);
        }
        String suffix = "";
        if (cut) {
            suffix = "...(truncated)";
        }
        return " path=" + escape(request.getRequestURI()) + " body=\"" + escape(body) + suffix + "\"";
    }

    /**
     * 요청을 처리한 컨트롤러 메서드에 {@link LogBodyOnFailure}가 붙어 있는지 본다.
     *
     * @param request 요청
     * @return 붙어 있으면 true. 컨트롤러까지 가지 못한 요청이면 false
     */
    private boolean bodyLoggingAllowed(HttpServletRequest request) {
        Object handler = request.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE);
        return handler instanceof HandlerMethod method && method.hasMethodAnnotation(LogBodyOnFailure.class);
    }

    /**
     * 사용자 입력이 로그 줄을 나누거나 가짜 줄을 만들지 못하게 역슬래시, 따옴표, 줄바꿈, 제어 문자를 이스케이프한다.
     *
     * @param value 이스케이프할 값
     * @return 한 줄로 안전하게 남길 수 있는 값
     */
    static String escape(String value) {
        StringBuilder escaped = new StringBuilder(value.length());
        for (char c : value.toCharArray()) {
            switch (c) {
                case '\\' -> escaped.append("\\\\");
                case '"' -> escaped.append("\\\"");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> appendPlainOrUnicode(escaped, c);
            }
        }
        return escaped.toString();
    }

    /**
     * 보이는 글자는 그대로, 그 밖의 제어 문자와 줄 구분 문자(U+2028, U+2029)는 {@code \\uXXXX}로 붙인다.
     *
     * @param escaped 결과를 쌓는 곳
     * @param c       글자
     */
    private static void appendPlainOrUnicode(StringBuilder escaped, char c) {
        if (Character.isISOControl(c) || c == '\u2028' || c == '\u2029') {
            escaped.append(String.format("\\u%04x", (int) c));
            return;
        }
        escaped.append(c);
    }

    /**
     * 요청을 처리한 컨트롤러의 경로 패턴을 돌려준다. 값(작업 공간 번호 등) 대신 이름이 남아 같은 API끼리 묶어 셀 수 있다.
     *
     * @param request 요청
     * @return 경로 패턴. 컨트롤러까지 가지 못한 요청이면 {@code UNMATCHED}
     */
    private String routeOf(HttpServletRequest request) {
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (pattern == null) {
            return UNMATCHED;
        }
        return pattern.toString();
    }

    /**
     * 짧은 traceId를 만든다. 사용자가 화면에서 옮겨 적기 쉽게 16자로 줄인다.
     *
     * @return 16자 16진수 traceId
     */
    private static String newTraceId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }
}
