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
        @DisplayName("위조되거나 깨진 토큰의 API 요청은 401로 응답하고 TOKEN_INVALID로 기록한다")
        void invalidTokenIsRecorded(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = requestWithTokenFailure("POST", "/api/workspaces/3/lines",
                    AccessTokenVerification.Status.INVALID);
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            handler.commence(request, response, new InsufficientAuthenticationException("no token"));

            // then
            assertThat(response.getStatus()).isEqualTo(401);
            assertThat(output).contains(
                    "SecurityError code=TOKEN_INVALID status=401 method=POST path=/api/workspaces/3/lines");
        }

        @Test
        @DisplayName("만료된 토큰의 API 요청은 401로 응답하지만 기록하지 않는다")
        void expiredTokenIsNotRecorded(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = requestWithTokenFailure("POST", "/api/workspaces/3/lines",
                    AccessTokenVerification.Status.EXPIRED);
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            handler.commence(request, response, new InsufficientAuthenticationException("no token"));

            // then
            assertThat(response.getStatus()).isEqualTo(401);
            assertThat(output).doesNotContain("SecurityError");
        }

        @Test
        @DisplayName("토큰 없는 API 요청은 401로 응답하지만 기록하지 않는다")
        void missingTokenIsNotRecorded(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/me");
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            handler.commence(request, response, new InsufficientAuthenticationException("no token"));

            // then
            assertThat(response.getStatus()).isEqualTo(401);
            assertThat(output).doesNotContain("SecurityError");
        }

        @Test
        @DisplayName("화면 요청은 요청한 경로를 returnTo로 붙여 로그인 화면으로 보낸다")
        void pageRequestRedirectsToLogin() throws Exception {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/workspace/3");
            request.setQueryString("tab=sql");
            MockHttpServletResponse response = new MockHttpServletResponse();

            // when
            handler.commence(request, response, new InsufficientAuthenticationException("no token"));

            // then
            assertThat(response.getRedirectedUrl()).isEqualTo("/login?returnTo=/workspace/3?tab%3Dsql");
        }

        @Test
        @DisplayName("로그에 쿼리 문자열을 남기지 않는다")
        void doesNotLogQueryString(CapturedOutput output) throws Exception {
            // given
            MockHttpServletRequest request = requestWithTokenFailure("GET", "/api/auth/me",
                    AccessTokenVerification.Status.INVALID);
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

    @Nested
    @DisplayName("로그인 실패")
    class LoginFailure {

        @Test
        @DisplayName("이메일 원문 없이 계정 해시 앞 8자리와 함께 기록한다")
        void recordsAccountFingerprintInsteadOfEmail(CapturedOutput output) {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/login");
            String email = "someone@example.com";

            // when
            handler.recordLoginFailure(SecurityErrorCode.LOGIN_FAILED, 302, request, email);

            // then
            assertThat(output)
                    .contains("SecurityError code=LOGIN_FAILED status=302 method=POST path=/login account="
                            + LoginAttemptLimiter.accountFingerprint(email))
                    .doesNotContain(email);
        }

        @Test
        @DisplayName("대소문자와 앞뒤 공백만 다른 이메일은 같은 계정 해시가 된다")
        void sameFingerprintForNormalizedEmail() {
            // when
            String original = LoginAttemptLimiter.accountFingerprint("someone@example.com");
            String variant = LoginAttemptLimiter.accountFingerprint("  SomeOne@Example.com ");

            // then
            assertThat(variant).isEqualTo(original).hasSize(8);
        }

        @Test
        @DisplayName("인증 저장소 장애는 ERROR로 기록한다")
        void authStoreOutageIsError(CapturedOutput output) {
            // given
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/login");

            // when
            handler.recordLoginFailure(SecurityErrorCode.AUTH_STORE_UNAVAILABLE, 503, request, "someone@example.com");

            // then
            assertThat(output).containsPattern("ERROR.*SecurityError code=AUTH_STORE_UNAVAILABLE status=503");
        }
    }

    /**
     * JWT 필터가 토큰 검증 실패 이유를 남긴 상태의 요청을 만든다.
     *
     * @param method  HTTP 메서드
     * @param path    요청 경로
     * @param failure 토큰 검증 실패 이유
     * @return 테스트 요청
     */
    private MockHttpServletRequest requestWithTokenFailure(String method, String path,
                                                           AccessTokenVerification.Status failure) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setAttribute(JwtAuthenticationFilter.TOKEN_FAILURE_ATTRIBUTE, failure);
        return request;
    }
}
