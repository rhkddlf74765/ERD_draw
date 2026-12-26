package com.example.ERD_generator.log;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.example.ERD_generator.support.UnitTest;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;

@UnitTest
@DisplayName("요청 로그 필터")
class RequestLogFilterTest {

    private final RequestLogFilter filter = new RequestLogFilter(new FailedRequestBody());
    private final Logger logger = (Logger) LoggerFactory.getLogger(RequestLogFilter.class);
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

    /**
     * 필터가 남기는 로그 이벤트를 모으기 시작한다. 출력 형식과 상관없이 필드를 직접 검사하기 위해서다.
     */
    @BeforeEach
    void startCapturing() {
        appender.start();
        logger.addAppender(appender);
    }

    /**
     * 로그 이벤트 모으기를 멈춘다.
     */
    @AfterEach
    void stopCapturing() {
        logger.detachAppender(appender);
    }

    @Nested
    @DisplayName("traceId")
    class TraceId {

        @Test
        @DisplayName("요청마다 16자 traceId를 응답 헤더에 넣는다")
        void addsTraceIdHeader() throws Exception {
            // given
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            filter.doFilter(new MockHttpServletRequest("GET", "/api/workspaces"), response, new MockFilterChain());

            // then
            assertThat(response.getHeader(RequestLogFilter.TRACE_ID_HEADER)).hasSize(16);
        }

        @Test
        @DisplayName("요청을 처리하는 동안 같은 traceId를 MDC에서 읽을 수 있다")
        void exposesTraceIdToMdcDuringRequest() throws Exception {
            // given
            AtomicReference<String> seen = new AtomicReference<>();
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            filter.doFilter(new MockHttpServletRequest("GET", "/api/workspaces"), response, chainRecordingMdc(seen));

            // then
            assertThat(seen.get()).isEqualTo(response.getHeader(RequestLogFilter.TRACE_ID_HEADER));
        }

        @Test
        @DisplayName("요청 처리 중 예외가 나도 끝나면 MDC의 traceId를 지운다")
        void clearsMdcEvenWhenRequestFails() {
            // given
            MockFilterChain failingChain = new MockFilterChain(new HttpServlet() {
                @Override
                protected void service(HttpServletRequest req, HttpServletResponse res) throws ServletException {
                    throw new ServletException("boom");
                }
            });

            // when
            assertThatThrownBy(() -> filter.doFilter(
                    new MockHttpServletRequest("POST", "/api/feedback"), new MockHttpServletResponse(), failingChain))
                    .isInstanceOf(ServletException.class);

            // then
            assertThat(MDC.get(RequestLogFilter.TRACE_ID_KEY)).isNull();
        }

        @Test
        @DisplayName("화면 파일 요청에는 traceId도 접근 로그도 남기지 않는다")
        void skipsStaticFiles() throws Exception {
            // given
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            filter.doFilter(new MockHttpServletRequest("GET", "/dist/assets/workspace.js"), response, new MockFilterChain());

            // then
            assertThat(response.getHeader(RequestLogFilter.TRACE_ID_HEADER)).isNull();
            assertThat(appender.list).isEmpty();
        }
    }

    @Nested
    @DisplayName("접근 로그")
    class AccessLog {

        @Test
        @DisplayName("값을 메시지에 섞지 않고 메서드, 경로 패턴, 상태 코드, 처리 시간을 필드로 남긴다")
        void writesFieldsWithFixedMessage() throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/workspaces/12/lines");

            // when
            filter.doFilter(request, new MockHttpServletResponse(), controllerChain("notAllowed", 200));

            // then
            ILoggingEvent event = onlyEvent();
            assertThat(event.getFormattedMessage()).isEqualTo(RequestLogFilter.MESSAGE);
            assertThat(fieldsOf(event))
                    .containsEntry(RequestLogFilter.METHOD, "GET")
                    .containsEntry(RequestLogFilter.ROUTE, "/api/workspaces/{workspaceId}/lines")
                    .containsEntry(RequestLogFilter.STATUS_CODE, 200)
                    .containsKey(RequestLogFilter.DURATION);
        }

        @ParameterizedTest(name = "상태 {0} → {1}")
        @CsvSource({"200, INFO", "302, INFO", "404, WARN", "500, ERROR"})
        @DisplayName("레벨은 상태 코드로 정한다: 5xx는 ERROR, 4xx는 WARN, 그 밖에는 INFO")
        void choosesLevelByStatus(int status, String level) throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/workspaces");

            // when
            filter.doFilter(request, new MockHttpServletResponse(), controllerChain("notAllowed", status));

            // then
            assertThat(onlyEvent().getLevel()).isEqualTo(Level.toLevel(level));
        }

        @Test
        @DisplayName("보안 필터가 막아 컨트롤러까지 가지 못한 요청은 경로 패턴을 UNMATCHED로 남긴다")
        void marksUnmatchedRoute() throws Exception {
            // given
            MockHttpServletResponse response = new MockHttpServletResponse();
            response.setStatus(401);

            // when
            filter.doFilter(new MockHttpServletRequest("GET", "/api/auth/me"), response, new MockFilterChain());

            // then
            assertThat(fieldsOf(onlyEvent())).containsEntry(RequestLogFilter.ROUTE, "UNMATCHED");
        }

        @Test
        @DisplayName("예외가 필터 밖으로 나오면 상태 코드 500, ERROR로 남긴다")
        void writesServerErrorWhenExceptionEscapes() {
            // given
            MockFilterChain failingChain = new MockFilterChain(new HttpServlet() {
                @Override
                protected void service(HttpServletRequest req, HttpServletResponse res) throws ServletException {
                    throw new ServletException("boom");
                }
            });

            // when
            assertThatThrownBy(() -> filter.doFilter(
                    new MockHttpServletRequest("POST", "/api/feedback"), new MockHttpServletResponse(), failingChain))
                    .isInstanceOf(ServletException.class);

            // then
            ILoggingEvent event = onlyEvent();
            assertThat(event.getLevel()).isEqualTo(Level.ERROR);
            assertThat(fieldsOf(event)).containsEntry(RequestLogFilter.STATUS_CODE, 500);
        }

        @Test
        @DisplayName("본문 기록을 허용한 메서드의 요청이 실패하면 실제 주소와 본문 필드를 함께 남긴다")
        void addsBodyFieldsWhenAllowedRequestFails() throws Exception {
            // given
            MockHttpServletRequest request = jsonRequest("POST", "/api/workspaces/12/lines", "{\"content\":\"Entity A\"}");

            // when
            filter.doFilter(request, new MockHttpServletResponse(), controllerChain("allowed", 400));

            // then
            assertThat(fieldsOf(onlyEvent()))
                    .containsEntry(FailedRequestBody.URL_PATH, "/api/workspaces/12/lines")
                    .containsEntry(FailedRequestBody.BODY_CONTENT, "{\"content\":\"Entity A\"}");
        }

        @Test
        @DisplayName("성공한 요청은 본문 기록을 허용한 메서드라도 본문 필드를 남기지 않는다")
        void skipsBodyFieldsWhenRequestSucceeds() throws Exception {
            // given
            MockHttpServletRequest request = jsonRequest("POST", "/api/workspaces/12/lines", "{\"content\":\"Entity A\"}");

            // when
            filter.doFilter(request, new MockHttpServletResponse(), controllerChain("allowed", 200));

            // then
            assertThat(fieldsOf(onlyEvent())).doesNotContainKey(FailedRequestBody.BODY_CONTENT);
        }
    }

    @Nested
    @DisplayName("오류 화면으로 다시 디스패치될 때")
    class ErrorDispatch {

        @Test
        @DisplayName("처음 요청의 traceId를 MDC에 되살린다")
        void restoresOriginalTraceId() throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/me");
            MockHttpServletResponse response = new MockHttpServletResponse();
            filter.doFilter(request, response, new MockFilterChain());
            AtomicReference<String> seen = new AtomicReference<>();
            turnIntoErrorDispatch(request);

            // when
            filter.doFilter(request, response, chainRecordingMdc(seen));

            // then
            assertThat(seen.get()).isEqualTo(response.getHeader(RequestLogFilter.TRACE_ID_HEADER));
        }

        @Test
        @DisplayName("접근 로그를 다시 남기지 않고, 끝나면 MDC를 비운다")
        void doesNotWriteAccessLogAgain() throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/me");
            MockHttpServletResponse response = new MockHttpServletResponse();
            response.setStatus(401);
            filter.doFilter(request, response, new MockFilterChain());
            turnIntoErrorDispatch(request);

            // when
            filter.doFilter(request, response, new MockFilterChain());

            // then
            assertThat(appender.list).hasSize(1);
            assertThat(MDC.get(RequestLogFilter.TRACE_ID_KEY)).isNull();
        }

        /**
         * 컨테이너가 {@code /error}로 다시 디스패치할 때처럼 디스패치 종류와 오류 주소 속성을 넣는다.
         * Spring의 필터는 디스패치 종류가 아니라 오류 주소 속성으로 오류 디스패치를 알아본다.
         *
         * @param request 처음 요청에 썼던 요청
         */
        private void turnIntoErrorDispatch(MockHttpServletRequest request) {
            request.setDispatcherType(DispatcherType.ERROR);
            request.setAttribute(RequestDispatcher.ERROR_REQUEST_URI, request.getRequestURI());
        }
    }

    /**
     * 필터가 남긴 로그 이벤트가 하나뿐인지 확인하고 그 이벤트를 돌려준다.
     *
     * @return 유일한 로그 이벤트
     */
    private ILoggingEvent onlyEvent() {
        assertThat(appender.list).hasSize(1);
        return appender.list.get(0);
    }

    /**
     * 로그 이벤트의 필드를 이름으로 찾을 수 있게 모은다.
     *
     * @param event 로그 이벤트
     * @return 필드 이름과 값
     */
    private Map<String, Object> fieldsOf(ILoggingEvent event) {
        return event.getKeyValuePairs().stream().collect(Collectors.toMap(pair -> pair.key, pair -> pair.value));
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

    /**
     * 다음 단계에서 MDC의 traceId를 읽어 두는 필터 체인을 만든다.
     *
     * @param seen 읽은 traceId를 담을 곳
     * @return MDC를 읽는 필터 체인
     */
    private MockFilterChain chainRecordingMdc(AtomicReference<String> seen) {
        return new MockFilterChain(new HttpServlet() {
            @Override
            protected void service(HttpServletRequest req, HttpServletResponse res) {
                seen.set(MDC.get(RequestLogFilter.TRACE_ID_KEY));
            }
        });
    }

    /**
     * 컨트롤러처럼 본문을 읽고, 처리한 메서드와 경로 패턴을 요청 속성에 남긴 뒤 상태 코드를 정하는 필터 체인을 만든다.
     *
     * @param handlerName {@link FakeController}의 메서드 이름
     * @param status      응답 상태 코드
     * @return 필터 체인
     */
    private MockFilterChain controllerChain(String handlerName, int status) {
        return new MockFilterChain(new HttpServlet() {
            @Override
            protected void service(HttpServletRequest req, HttpServletResponse res) throws java.io.IOException {
                req.getInputStream().readAllBytes();
                req.setAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE, FakeController.handler(handlerName));
                req.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/workspaces/{workspaceId}/lines");
                res.setStatus(status);
            }
        });
    }

    /** 본문 기록을 허용한 메서드와 허용하지 않은 메서드를 가진 시험용 컨트롤러 */
    static class FakeController {

        /** 본문 기록을 허용한 메서드 */
        @LogBodyOnFailure
        public void allowed() {
        }

        /** 본문 기록을 허용하지 않은 메서드 */
        public void notAllowed() {
        }

        /**
         * 이름으로 이 컨트롤러의 메서드를 찾아 처리 메서드 정보로 만든다.
         *
         * @param name 메서드 이름
         * @return 처리 메서드 정보
         */
        static HandlerMethod handler(String name) {
            try {
                return new HandlerMethod(new FakeController(), FakeController.class.getMethod(name));
            } catch (NoSuchMethodException e) {
                throw new IllegalStateException(e);
            }
        }
    }
}
