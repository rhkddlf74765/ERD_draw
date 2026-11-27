package com.example.ERD_generator.auth;

import com.example.ERD_generator.support.UnitTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.web.csrf.MissingCsrfTokenException;

import static org.assertj.core.api.Assertions.assertThat;

@UnitTest
@ExtendWith(OutputCaptureExtension.class)
@DisplayName("보안 오류 처리")
class SecurityErrorHandlerTest {

    private final SecurityErrorHandler handler = new SecurityErrorHandler();

    @Nested
    @DisplayName("인증 실패")
    class Unauthenticated {

        @Test
        @DisplayName("API 요청은 401로 응답하고 UNAUTHENTICATED로 기록한다")
        void apiRequestGets401(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/workspaces/3/lines");
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            handler.commence(request, response, new InsufficientAuthenticationException("no token"));

            // then
            assertThat(response.getStatus()).isEqualTo(401);
            assertThat(output).contains(
                    "SecurityError code=UNAUTHENTICATED status=401 method=POST path=/api/workspaces/3/lines");
        }

        @Test
        @DisplayName("화면 요청은 로그인 화면으로 보내고 기록한다")
        void pageRequestRedirectsToLogin(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/workspace/3");
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            handler.commence(request, response, new InsufficientAuthenticationException("no token"));

            // then
            assertThat(response.getRedirectedUrl()).isEqualTo("/login");
            assertThat(output).contains("SecurityError code=UNAUTHENTICATED status=302 method=GET path=/workspace/3");
        }

        @Test
        @DisplayName("로그에 쿼리 문자열을 남기지 않는다")
        void doesNotLogQueryString(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/me");
            request.setQueryString("token=secret-value");
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            handler.commence(request, response, new InsufficientAuthenticationException("no token"));

            // then
            assertThat(output).contains("path=/api/auth/me").doesNotContain("secret-value");
        }
    }

    @Nested
    @DisplayName("접근 거부")
    class AccessDenied {

        @Test
        @DisplayName("CSRF 토큰 검사 실패는 403으로 응답하고 CSRF_REJECTED로 기록한다")
        void csrfFailureIsRecordedSeparately(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/logout");
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            handler.handle(request, response, new MissingCsrfTokenException(null));

            // then
            assertThat(response.getStatus()).isEqualTo(403);
            assertThat(output).contains("SecurityError code=CSRF_REJECTED status=403 method=POST path=/api/auth/logout");
        }

        @Test
        @DisplayName("권한이 없는 요청은 403으로 응답하고 ACCESS_DENIED로 기록한다")
        void accessDeniedIsRecorded(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/admin/users");
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            handler.handle(request, response, new AccessDeniedException("denied"));

            // then
            assertThat(response.getStatus()).isEqualTo(403);
            assertThat(output).contains("SecurityError code=ACCESS_DENIED status=403 method=GET path=/api/admin/users");
        }
    }

    @Nested
    @DisplayName("다른 출처 차단")
    class CrossSite {

        @Test
        @DisplayName("기존과 같은 403 JSON 본문으로 응답하고 CROSS_SITE_BLOCKED로 기록한다")
        void rejectsWithSameBody(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/logout");
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            handler.rejectCrossSite(request, response);

            // then
            assertThat(response.getStatus()).isEqualTo(403);
            assertThat(response.getContentAsString()).isEqualTo("{\"message\":\"Cross-site request blocked\"}");
            assertThat(output).contains(
                    "SecurityError code=CROSS_SITE_BLOCKED status=403 method=POST path=/api/auth/logout");
        }
    }
}
