package com.example.ERD_generator.log;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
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
