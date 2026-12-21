package com.example.ERD_generator.log;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.MDC;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.util.ContentCachingRequestWrapper;

@UnitTest
@DisplayName("요청 로그 필터")
class RequestLogFilterTest {

    private final RequestLogFilter filter = new RequestLogFilter();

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
        MockFilterChain chain = new MockFilterChain(new jakarta.servlet.http.HttpServlet() {
            @Override
            protected void service(jakarta.servlet.http.HttpServletRequest req,
                                   jakarta.servlet.http.HttpServletResponse res) {
                seen.set(MDC.get(RequestLogFilter.TRACE_ID_KEY));
            }
        });

        // when
        filter.doFilter(new MockHttpServletRequest("GET", "/api/workspaces"), response, chain);

        // then
        assertThat(seen.get()).isEqualTo(response.getHeader(RequestLogFilter.TRACE_ID_HEADER));
    }

    @Test
    @DisplayName("요청 처리 중 예외가 나도 끝나면 MDC의 traceId를 지운다")
    void clearsMdcEvenWhenRequestFails() {
        // given
        MockFilterChain failingChain = new MockFilterChain(new jakarta.servlet.http.HttpServlet() {
            @Override
            protected void service(jakarta.servlet.http.HttpServletRequest req,
                                   jakarta.servlet.http.HttpServletResponse res) throws ServletException {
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

    @Nested
    @ExtendWith(OutputCaptureExtension.class)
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
        @DisplayName("결과 줄을 다시 남기지 않고, 끝나면 MDC를 비운다")
        void doesNotWriteResultLineAgain(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/me");
            MockHttpServletResponse response = new MockHttpServletResponse();
            response.setStatus(401);
            filter.doFilter(request, response, new MockFilterChain());
            turnIntoErrorDispatch(request);

            // when
            filter.doFilter(request, response, new MockFilterChain());

            // then
            assertThat(output.getOut().split("Request method=GET", -1)).hasSize(2);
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

        /**
         * 다음 단계에서 MDC의 traceId를 읽어 두는 필터 체인을 만든다.
         *
         * @param seen 읽은 traceId를 담을 곳
         * @return MDC를 읽는 필터 체인
         */
        private MockFilterChain chainRecordingMdc(AtomicReference<String> seen) {
            return new MockFilterChain(new jakarta.servlet.http.HttpServlet() {
                @Override
                protected void service(jakarta.servlet.http.HttpServletRequest req,
                                       jakarta.servlet.http.HttpServletResponse res) {
                    seen.set(MDC.get(RequestLogFilter.TRACE_ID_KEY));
                }
            });
        }
    }

    @Nested
    @ExtendWith(OutputCaptureExtension.class)
    @DisplayName("실패한 요청의 본문 기록")
    class FailureBody {

        @Test
        @DisplayName("본문 기록을 허용한 메서드의 요청이 실패하면 실제 주소와 본문을 결과 줄에 남긴다")
        void writesPathAndBodyWhenAllowedRequestFails(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = jsonRequest("POST", "/api/workspaces/12/lines", "{\"content\":\"Entity A\"}");

            // when
            filter.doFilter(request, new MockHttpServletResponse(), controllerChain("allowed", 400, new AtomicReference<>()));

            // then
            assertThat(output.getOut())
                    .contains("status=400 ms=")
                    .contains("path=/api/workspaces/12/lines body=\"{\\\"content\\\":\\\"Entity A\\\"}\"");
        }

        @Test
        @DisplayName("성공한 요청은 본문을 남기지 않는다")
        void skipsBodyWhenRequestSucceeds(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = jsonRequest("POST", "/api/workspaces/12/lines", "{\"content\":\"Entity A\"}");

            // when
            filter.doFilter(request, new MockHttpServletResponse(), controllerChain("allowed", 200, new AtomicReference<>()));

            // then
            assertThat(output.getOut()).contains("status=200").doesNotContain("body=");
        }

        @Test
        @DisplayName("본문 기록을 허용하지 않은 메서드의 요청은 실패해도 본문을 남기지 않는다")
        void skipsBodyWhenMethodIsNotAllowed(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = jsonRequest("PUT", "/api/workspaces/12/diagrams/erd", "{\"nodes\":[]}");

            // when
            filter.doFilter(request, new MockHttpServletResponse(), controllerChain("notAllowed", 400, new AtomicReference<>()));

            // then
            assertThat(output.getOut()).contains("status=400").doesNotContain("body=");
        }

        @Test
        @DisplayName("작업 공간 밖 요청(가입, 의견)은 본문을 복사해 두지도 않는다")
        void doesNotCacheBodyOutsideWorkspaces() throws Exception {
            // given
            MockHttpServletRequest request = jsonRequest("POST", "/api/auth/signup", "{\"password\":\"secret\"}");
            AtomicReference<HttpServletRequest> seen = new AtomicReference<>();

            // when
            filter.doFilter(request, new MockHttpServletResponse(), controllerChain("allowed", 400, seen));

            // then
            assertThat(seen.get()).isNotInstanceOf(ContentCachingRequestWrapper.class);
        }

        @Test
        @DisplayName("본문의 줄바꿈과 따옴표를 이스케이프해 가짜 로그 줄을 만들 수 없다")
        void escapesLineBreaksAndQuotes(CapturedOutput output) throws Exception {
            // given
            String forged = "A\nRequest method=GET route=/ status=200 ms=1 \"";
            MockHttpServletRequest request = jsonRequest("POST", "/api/workspaces/12/lines", forged);

            // when
            filter.doFilter(request, new MockHttpServletResponse(), controllerChain("allowed", 400, new AtomicReference<>()));

            // then
            assertThat(output.getOut())
                    .contains("body=\"A\\nRequest method=GET route=/ status=200 ms=1 \\\"\"")
                    .doesNotContain(System.lineSeparator() + "Request method=GET route=/ status=200");
        }

        @Test
        @DisplayName("길이 제한을 넘는 본문은 잘라서 남긴다")
        void truncatesLongBody(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = jsonRequest("POST", "/api/workspaces/12/lines", "a".repeat(2100));

            // when
            filter.doFilter(request, new MockHttpServletResponse(), controllerChain("allowed", 400, new AtomicReference<>()));

            // then
            assertThat(output.getOut())
                    .contains("a".repeat(2000) + "...(truncated)\"")
                    .doesNotContain("a".repeat(2001));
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
         * 컨트롤러처럼 본문을 읽고, 처리한 메서드를 요청 속성에 남긴 뒤 상태 코드를 정하는 필터 체인을 만든다.
         *
         * @param handlerName {@link FakeController}의 메서드 이름
         * @param status      응답 상태 코드
         * @param seen        체인이 받은 요청을 담을 곳
         * @return 필터 체인
         */
        private MockFilterChain controllerChain(String handlerName, int status, AtomicReference<HttpServletRequest> seen) {
            return new MockFilterChain(new jakarta.servlet.http.HttpServlet() {
                @Override
                protected void service(HttpServletRequest req, jakarta.servlet.http.HttpServletResponse res)
                        throws java.io.IOException {
                    seen.set(req);
                    req.getInputStream().readAllBytes();
                    try {
                        req.setAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE,
                                new HandlerMethod(new FakeController(), FakeController.class.getMethod(handlerName)));
                    } catch (NoSuchMethodException e) {
                        throw new IllegalStateException(e);
                    }
                    req.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, "/api/workspaces/{workspaceId}/lines");
                    res.setStatus(status);
                }
            });
        }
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
    }

    @Test
    @DisplayName("화면 파일 요청에는 traceId를 붙이지 않는다")
    void skipsStaticFiles() throws Exception {
        // given
        MockHttpServletResponse response = new MockHttpServletResponse();

        // when
        filter.doFilter(new MockHttpServletRequest("GET", "/dist/assets/workspace.js"), response, new MockFilterChain());

        // then
        assertThat(response.getHeader(RequestLogFilter.TRACE_ID_HEADER)).isNull();
    }
}
