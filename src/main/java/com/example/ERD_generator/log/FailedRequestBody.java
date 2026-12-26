package com.example.ERD_generator.log;

import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.util.ContentCachingRequestWrapper;

/**
 * 실패한 요청의 본문을 접근 로그에 덧붙이는 일을 맡는다.
 * 본문을 담아 둘 요청을 고르고, 요청이 끝난 뒤 처리한 메서드에 {@link LogBodyOnFailure}가 있을 때만 실제 주소와 본문을 필드로 붙인다.
 * 줄바꿈이나 따옴표로 가짜 로그 줄을 만드는 것은 JSON 로그 인코더가 이스케이프해 막으므로 여기서는 다루지 않는다.
 */
@Component
public class FailedRequestBody {

    /** 실패한 요청의 실제 주소(쿼리 문자열 제외) 필드 */
    static final String URL_PATH = "url.path";

    /** 실패한 요청의 본문 필드 */
    static final String BODY_CONTENT = "http.request.body.content";

    /** 본문이 길이 제한에 걸려 잘렸는지 나타내는 필드 */
    static final String BODY_TRUNCATED = "http.request.body.truncated";

    /** 본문을 담아 둘 수 있는 경로. 로그인·가입·의견의 본문은 메모리에도 복사하지 않도록 범위를 좁힌다 */
    private static final String CANDIDATE_PREFIX = "/api/workspaces";

    /** 본문을 담아 둘 수 있는 쓰기 메서드 */
    private static final Set<String> CANDIDATE_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    /** 담아 둘 본문의 최대 바이트. 한글 한 글자는 3바이트라 {@link #MAX_CHARS}자를 넉넉히 담는다 */
    private static final int CACHE_LIMIT_BYTES = 8 * 1024;

    /** 로그에 남길 본문의 최대 글자 수. 줄 입력(255자)은 잘리지 않는다 */
    private static final int MAX_CHARS = 2000;

    /**
     * 작업 공간 아래 쓰기 요청이면 컨트롤러가 읽는 본문을 복사해 두는 래퍼로 감싼다.
     * 이 시점에는 어느 메서드가 처리할지 모르므로 경로와 메서드로만 고르고, 남길지는 요청이 끝난 뒤 {@link #appendTo}가 정한다.
     *
     * @param request 요청
     * @return 본문 후보면 래퍼, 아니면 받은 요청 그대로
     */
    public HttpServletRequest wrapIfCandidate(HttpServletRequest request) {
        boolean candidate = request.getRequestURI().startsWith(CANDIDATE_PREFIX)
                && CANDIDATE_METHODS.contains(request.getMethod());
        if (!candidate) {
            return request;
        }
        return new ContentCachingRequestWrapper(request, CACHE_LIMIT_BYTES);
    }

    /**
     * 처리한 메서드에 {@link LogBodyOnFailure}가 있고 읽힌 본문이 있으면, 실제 주소와 본문을 로그 필드로 붙인다.
     * 보안 필터가 막아 컨트롤러까지 가지 못한 요청은 처리한 메서드도 읽힌 본문도 없어 붙이지 않는다.
     * 실패한 요청인지는 부르는 쪽이 판단한다.
     *
     * @param event   필드를 붙일 로그
     * @param request 요청. {@link #wrapIfCandidate}가 돌려준 요청이어야 본문을 꺼낼 수 있다
     */
    public void appendTo(LoggingEventBuilder event, HttpServletRequest request) {
        if (!(request instanceof ContentCachingRequestWrapper cached) || !allowedByHandler(request)) {
            return;
        }
        byte[] content = cached.getContentAsByteArray();
        if (content.length == 0) {
            return;
        }
        String body = new String(content, StandardCharsets.UTF_8);
        boolean truncated = content.length >= CACHE_LIMIT_BYTES || body.length() > MAX_CHARS;
        if (body.length() > MAX_CHARS) {
            body = body.substring(0, MAX_CHARS);
        }
        event.addKeyValue(URL_PATH, request.getRequestURI())
                .addKeyValue(BODY_CONTENT, body)
                .addKeyValue(BODY_TRUNCATED, truncated);
    }

    /**
     * 요청을 처리한 컨트롤러 메서드에 {@link LogBodyOnFailure}가 붙어 있는지 본다.
     *
     * @param request 요청
     * @return 붙어 있으면 true. 컨트롤러까지 가지 못한 요청이면 false
     */
    private boolean allowedByHandler(HttpServletRequest request) {
        Object handler = request.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE);
        return handler instanceof HandlerMethod method && method.hasMethodAnnotation(LogBodyOnFailure.class);
    }
}
