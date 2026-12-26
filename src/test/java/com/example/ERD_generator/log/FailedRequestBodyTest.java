package com.example.ERD_generator.log;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.example.ERD_generator.support.UnitTest;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.util.ContentCachingRequestWrapper;

@UnitTest
@DisplayName("실패한 요청 본문")
class FailedRequestBodyTest {

    private final FailedRequestBody failedRequestBody = new FailedRequestBody();
    private final Logger logger = (Logger) LoggerFactory.getLogger(FailedRequestBodyTest.class);
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

    /**
     * 시험용 로거로 남긴 이벤트를 모으기 시작한다.
     */
    @BeforeEach
    void startCapturing() {
        appender.start();
        logger.addAppender(appender);
    }

    /**
     * 이벤트 모으기를 멈춘다.
     */
    @AfterEach
    void stopCapturing() {
        logger.detachAppender(appender);
    }

    @Nested
    @DisplayName("본문을 담아 둘 요청 고르기")
    class WrapIfCandidate {

        @Test
        @DisplayName("작업 공간 아래 쓰기 요청은 본문을 복사해 두는 래퍼로 감싼다")
        void wrapsWorkspaceWriteRequest() {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/workspaces/12/lines");

            // when
            HttpServletRequest result = failedRequestBody.wrapIfCandidate(request);

            // then
            assertThat(result).isInstanceOf(ContentCachingRequestWrapper.class);
        }

        @Test
        @DisplayName("작업 공간 밖 요청(가입, 로그인, 의견)은 감싸지 않아 본문이 메모리에 복사되지 않는다")
        void doesNotWrapOutsideWorkspaces() {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/signup");

            // when
            HttpServletRequest result = failedRequestBody.wrapIfCandidate(request);

            // then
            assertThat(result).isSameAs(request);
        }

        @Test
        @DisplayName("작업 공간 아래라도 읽기 요청은 감싸지 않는다")
        void doesNotWrapReadRequest() {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/workspaces/12/editor-state");

            // when
            HttpServletRequest result = failedRequestBody.wrapIfCandidate(request);

            // then
            assertThat(result).isSameAs(request);
        }
    }

    @Nested
    @DisplayName("로그에 본문 필드 붙이기")
    class AppendTo {

        @Test
        @DisplayName("본문 기록을 허용한 메서드가 처리했으면 실제 주소와 본문을 필드로 붙인다")
        void appendsPathAndBody() throws IOException {
            // given
            HttpServletRequest request = handledRequest("{\"content\":\"Entity A\"}", "allowed");

            // when
            Map<String, Object> fields = appendAndCollect(request);

            // then
            assertThat(fields)
                    .containsEntry(FailedRequestBody.URL_PATH, "/api/workspaces/12/lines")
                    .containsEntry(FailedRequestBody.BODY_CONTENT, "{\"content\":\"Entity A\"}")
                    .containsEntry(FailedRequestBody.BODY_TRUNCATED, false);
        }

        @Test
        @DisplayName("한글 본문을 깨지지 않게 UTF-8로 읽는다")
        void readsKoreanAsUtf8() throws IOException {
            // given
            HttpServletRequest request = handledRequest("{\"content\":\"고객 주문\"}", "allowed");

            // when
            Map<String, Object> fields = appendAndCollect(request);

            // then
            assertThat(fields).containsEntry(FailedRequestBody.BODY_CONTENT, "{\"content\":\"고객 주문\"}");
        }

        @Test
        @DisplayName("본문 기록을 허용하지 않은 메서드가 처리했으면 붙이지 않는다")
        void skipsWhenMethodIsNotAllowed() throws IOException {
            // given
            HttpServletRequest request = handledRequest("{\"nodes\":[]}", "notAllowed");

            // when
            Map<String, Object> fields = appendAndCollect(request);

            // then
            assertThat(fields).isEmpty();
        }

        @Test
        @DisplayName("보안 필터가 막아 컨트롤러까지 가지 못한 요청은 붙이지 않는다")
        void skipsWhenNoHandler() {
            // given
            HttpServletRequest request = failedRequestBody.wrapIfCandidate(
                    jsonRequest("POST", "/api/workspaces/12/lines", "{\"content\":\"Entity A\"}"));

            // when
            Map<String, Object> fields = appendAndCollect(request);

            // then
            assertThat(fields).isEmpty();
        }

        @Test
        @DisplayName("길이 제한을 넘는 본문은 2,000자로 자르고 잘렸다고 표시한다")
        void truncatesLongBody() throws IOException {
            // given
            HttpServletRequest request = handledRequest("a".repeat(2100), "allowed");

            // when
            Map<String, Object> fields = appendAndCollect(request);

            // then
            assertThat(fields)
                    .containsEntry(FailedRequestBody.BODY_CONTENT, "a".repeat(2000))
                    .containsEntry(FailedRequestBody.BODY_TRUNCATED, true);
        }
    }

    /**
     * 본문을 붙인 로그를 하나 남기고, 그 로그의 필드를 이름으로 찾을 수 있게 모은다.
     *
     * @param request 요청
     * @return 필드 이름과 값. 붙은 필드가 없으면 빈 맵
     */
    private Map<String, Object> appendAndCollect(HttpServletRequest request) {
        LoggingEventBuilder event = logger.atWarn().setMessage("test");
        failedRequestBody.appendTo(event, request);
        event.log();
        ILoggingEvent logged = appender.list.get(0);
        if (logged.getKeyValuePairs() == null) {
            return Map.of();
        }
        return logged.getKeyValuePairs().stream().collect(Collectors.toMap(pair -> pair.key, pair -> pair.value));
    }

    /**
     * 컨트롤러가 처리한 것처럼, 감싼 요청의 본문을 읽고 처리한 메서드를 요청 속성에 남긴다.
     *
     * @param body        본문
     * @param handlerName {@link RequestLogFilterTest.FakeController}의 메서드 이름
     * @return 처리가 끝난 요청
     * @throws IOException 본문을 읽지 못한 경우
     */
    private HttpServletRequest handledRequest(String body, String handlerName) throws IOException {
        HttpServletRequest request = failedRequestBody.wrapIfCandidate(
                jsonRequest("POST", "/api/workspaces/12/lines", body));
        request.getInputStream().readAllBytes();
        request.setAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE,
                RequestLogFilterTest.FakeController.handler(handlerName));
        return request;
    }

    /**
     * JSON 본문을 가진 요청을 만든다.
     *
     * @param method 요청 메서드
     * @param uri    요청 주소
     * @param body   본문
     * @return 요청
     */
    private MockHttpServletRequest jsonRequest(String method, String uri, String body) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        request.setContentType("application/json");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        return request;
    }
}
