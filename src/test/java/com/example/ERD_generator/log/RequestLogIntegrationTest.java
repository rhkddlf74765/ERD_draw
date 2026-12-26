package com.example.ERD_generator.log;

import static com.example.ERD_generator.log.LogSchemaAssert.accessLogsOf;
import static com.example.ERD_generator.log.LogSchemaAssert.assertAccessLog;
import static com.example.ERD_generator.log.LogSchemaAssert.assertBody;
import static com.example.ERD_generator.log.LogSchemaAssert.assertNoBody;
import static com.example.ERD_generator.log.LogSchemaAssert.at;
import static com.example.ERD_generator.log.LogSchemaAssert.parseAll;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.auth.JwtProvider;
import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.support.TestWorkspaces;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.workSpace.WorkSpace;
import com.example.ERD_generator.user.workSpace.workSpaceLine.WorkSpaceLineEditor;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.EntityManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 실제 서버에 HTTP 요청을 보내고, 출력된 로그가 docs/LOG_SCHEMA.md의 형식을 따르는지 검증한다.
 * MockMvc 통합 테스트는 이 필터를 거치지 않고 {@code /error} 재처리와 JSON 출력도 없어, 실제 서버로만 볼 수 있다.
 * 모든 테스트는 출력된 모든 줄이 JSON이고 공통 필드를 가지는지도 함께 확인한다.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(RequestLogIntegrationTest.FailingController.class)
@ExtendWith(OutputCaptureExtension.class)
@DisplayName("요청 로그 (실제 서버)")
class RequestLogIntegrationTest extends AbstractIntegrationTest {

    private static final String CSRF_TOKEN = "test-csrf-token";
    private static final String TRACE_ID_HEADER = "X-Trace-Id";
    private static final String FAILURE_PATH = "/api/log-test/failure";

    // 기본 설정이 redirect를 따라가지 않아 각 요청의 상태 코드를 그대로 본다
    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private EntityManager em;

    @Autowired
    private WorkSpaceLineEditor workSpaceLineEditor;

    // 테스트가 시작될 때까지 쌓인 출력 길이. 그 뒤에 나온 줄만 검사한다
    private int outputStart;

    /**
     * 테스트 전에 나온 출력의 끝을 기억한다. 컨텍스트를 띄우는 테스트 도구는 로그 설정이 적용되기 전에 일반 문자열로 찍기 때문이다.
     *
     * @param output 캡처한 출력
     */
    @BeforeEach
    void markOutputStart(CapturedOutput output) {
        outputStart = output.getAll().length();
    }

    /**
     * 테스트가 시작된 뒤에 나온 출력만 돌려준다.
     *
     * @param output 캡처한 출력
     * @return 테스트 중에 나온 출력
     */
    private String outputSinceStart(CapturedOutput output) {
        return output.getAll().substring(outputStart);
    }

    /**
     * 항상 예외를 던지는 테스트 전용 API. 실제 API로는 서버 오류(500)를 일부러 만들기 어려워서 둔다.
     */
    @TestConfiguration(proxyBeanMethods = false)
    @RestController
    static class FailingController {

        /**
         * 처리되지 않은 예외를 던진다.
         *
         * @return 반환하지 않는다
         * @throws IllegalStateException 항상
         */
        @GetMapping(FAILURE_PATH)
        String fail() {
            throw new IllegalStateException("log test failure");
        }
    }

    /**
     * 사용자와 빈 줄 하나가 있는 작업 공간을 커밋해 저장하고, 화면에서 고른 것처럼 선택 상태로 둔다.
     * 커밋하는 이유는 실제 서버의 요청 스레드가 테스트 트랜잭션을 보지 못하기 때문이다.
     *
     * @return 저장된 작업 공간 id
     */
    private Long createWorkspace() {
        Long workspaceId = transactionTemplate.execute(status -> {
            Long id = TestWorkspaces.create(em);
            WorkSpace workspace = em.find(WorkSpace.class, id);
            workspace.getOwner().selectWorkSpace(workspace);
            return id;
        });
        workSpaceLineEditor.initializeLines(workspaceId);
        return workspaceId;
    }

    /**
     * 작업 공간 주인의 Access 토큰 쿠키를 만든다.
     *
     * @param workspaceId 작업 공간 id
     * @return Cookie 헤더에 붙일 값
     */
    private String authCookieOf(Long workspaceId) {
        Long ownerId = transactionTemplate.execute(status -> em
                .createQuery("select w.owner.id from WorkSpace w where w.id = :id", Long.class)
                .setParameter("id", workspaceId)
                .getSingleResult());
        return "AUTH_TOKEN=" + jwtProvider.createAccessToken(ownerId, Role.USER);
    }

    /**
     * 올바른 CSRF 토큰을 붙여 실제 서버로 요청을 보낸다.
     *
     * @param method HTTP 메서드
     * @param path   요청 경로
     * @param body   JSON 본문. 없으면 null
     * @param cookie 추가할 Cookie 헤더 값. 없으면 null
     * @return 응답
     * @throws Exception 요청에 실패한 경우
     */
    private HttpResponse<String> send(String method, String path, String body, String cookie) throws Exception {
        String cookies = "XSRF-TOKEN=" + CSRF_TOKEN;
        if (cookie != null) {
            cookies = cookies + "; " + cookie;
        }
        HttpRequest.BodyPublisher publisher = HttpRequest.BodyPublishers.noBody();
        if (body != null) {
            publisher = HttpRequest.BodyPublishers.ofString(body);
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .header("X-XSRF-TOKEN", CSRF_TOKEN)
                .header("Cookie", cookies)
                .method(method, publisher)
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /**
     * 응답 헤더의 traceId로 그 요청의 접근 로그를 하나만 찾는다. 하나가 아니면 실패한다.
     *
     * 테스트 중에 나온 모든 줄이 JSON이고 공통 필드를 가지는지도 함께 확인한다.
     *
     * @param output   캡처한 출력
     * @param response 응답
     * @return 그 요청의 접근 로그
     */
    private JsonNode onlyAccessLog(CapturedOutput output, HttpResponse<String> response) {
        String traceId = response.headers().firstValue(TRACE_ID_HEADER).orElseThrow();
        List<JsonNode> logs = accessLogsOf(parseAll(outputSinceStart(output)), traceId);
        assertThat(logs).hasSize(1);
        return logs.get(0);
    }

    @Nested
    @DisplayName("정상 요청")
    class Success {

        @Test
        @DisplayName("화면 요청은 INFO 접근 로그 한 건을 남기고 trace.id가 응답 헤더와 같다")
        void pageRequest(CapturedOutput output) throws Exception {
            // when
            HttpResponse<String> response = send("GET", "/", null, null);

            // then
            assertThat(response.statusCode()).isEqualTo(200);
            JsonNode log = onlyAccessLog(output, response);
            assertAccessLog(log, "GET", 200);
            assertThat(at(log, "http.route").asText()).isEqualTo("/");
            assertNoBody(log);
        }

        @Test
        @DisplayName("본문 기록을 허용한 API도 성공하면 경로 패턴만 남기고 본문은 남기지 않는다")
        void successfulAllowedApi(CapturedOutput output) throws Exception {
            // given
            Long workspaceId = createWorkspace();
            String body = "{\"lineNumber\":1,\"content\":\"Entity A\"}";

            // when
            HttpResponse<String> response = send(
                    "POST", "/api/workspaces/" + workspaceId + "/lines", body, authCookieOf(workspaceId)
            );

            // then
            assertThat(response.statusCode()).isEqualTo(200);
            JsonNode log = onlyAccessLog(output, response);
            assertAccessLog(log, "POST", 200);
            assertThat(at(log, "http.route").asText()).isEqualTo("/api/workspaces/{workspaceId}/lines");
            assertNoBody(log);
        }

        @Test
        @DisplayName("정적 파일 요청은 traceId 헤더도 접근 로그도 남기지 않는다")
        void staticFile(CapturedOutput output) throws Exception {
            // when
            HttpResponse<String> response = send("GET", "/css/log-test.css", null, null);

            // then
            assertThat(response.headers().firstValue(TRACE_ID_HEADER)).isEmpty();
            assertThat(parseAll(outputSinceStart(output))).noneMatch(LogSchemaAssert::isAccessLog);
        }
    }

    @Nested
    @DisplayName("실패한 요청")
    class Failure {

        private Long workspaceId;
        private String cookie;

        /**
         * 실패를 만들 요청에 쓸 작업 공간과 로그인 쿠키를 준비한다.
         */
        @BeforeEach
        void setUp() {
            workspaceId = createWorkspace();
            cookie = authCookieOf(workspaceId);
        }

        @Test
        @DisplayName("본문 기록을 허용한 API가 실패하면 WARN과 함께 실제 주소와 보낸 본문을 그대로 남긴다")
        void allowedApiFailure(CapturedOutput output) throws Exception {
            // given
            String path = "/api/workspaces/" + (workspaceId + 100_000) + "/lines";
            String body = "{\"lineNumber\":1,\"content\":\"Entity 고객 주문\"}";

            // when
            HttpResponse<String> response = send("POST", path + "?debug=1", body, cookie);

            // then
            assertThat(response.statusCode()).isEqualTo(400);
            JsonNode log = onlyAccessLog(output, response);
            assertAccessLog(log, "POST", 400);
            assertBody(log, path, body);
        }

        @Test
        @DisplayName("JSON 형식이 틀린 요청도 본문을 남긴다")
        void malformedJson(CapturedOutput output) throws Exception {
            // given
            String path = "/api/workspaces/" + workspaceId + "/lines";
            String body = "{\"lineNumber\":1,\"content\":";

            // when
            HttpResponse<String> response = send("POST", path, body, cookie);

            // then
            assertThat(response.statusCode()).isEqualTo(400);
            JsonNode log = onlyAccessLog(output, response);
            assertAccessLog(log, "POST", 400);
            assertBody(log, path, body);
        }

        @Test
        @DisplayName("줄바꿈과 가짜 로그를 넣은 본문도 한 이벤트 안에 남고 가짜 접근 로그를 만들지 않는다")
        void injectedBody(CapturedOutput output) throws Exception {
            // given
            String path = "/api/workspaces/" + workspaceId + "/lines";
            String body = "A\n{\"message\":\"Request completed\",\"trace\":{\"id\":\"fakefakefakefake\"}}";

            // when
            HttpResponse<String> response = send("POST", path, body, cookie);

            // then
            JsonNode log = onlyAccessLog(output, response);
            assertBody(log, path, body);
            assertThat(accessLogsOf(parseAll(outputSinceStart(output)), "fakefakefakefake")).isEmpty();
        }

        @Test
        @DisplayName("본문 기록을 허용하지 않은 API가 실패하면 본문을 남기지 않고 보낸 값이 출력 어디에도 없다")
        void notAllowedApiFailure(CapturedOutput output) throws Exception {
            // given
            String body = "{\"type\":\"not-a-type\",\"message\":\"private-feedback-message\","
                    + "\"email\":\"private-contact@example.com\"}";

            // when
            HttpResponse<String> response = send("POST", "/api/feedback", body, null);

            // then
            assertThat(response.statusCode()).isEqualTo(400);
            JsonNode log = onlyAccessLog(output, response);
            assertAccessLog(log, "POST", 400);
            assertNoBody(log);
            assertThat(outputSinceStart(output))
                    .doesNotContain("private-feedback-message")
                    .doesNotContain("private-contact@example.com");
        }

        @Test
        @DisplayName("토큰 없는 요청(401)은 접근 로그를 한 건만 남기고 /error 처리 로그에도 같은 trace.id가 붙는다")
        void unauthenticated(CapturedOutput output) throws Exception {
            // when
            HttpResponse<String> response = send(
                    "POST", "/api/workspaces/" + workspaceId + "/lines", "{\"content\":\"A\"}", null
            );

            // then
            assertThat(response.statusCode()).isEqualTo(401);
            JsonNode log = onlyAccessLog(output, response);
            assertAccessLog(log, "POST", 401);
            assertThat(at(log, "http.route").asText()).isEqualTo("UNMATCHED");
            assertNoBody(log);
            String traceId = at(log, "trace.id").asText();
            assertThat(parseAll(outputSinceStart(output)))
                    .filteredOn(event -> traceId.equals(at(event, "trace.id").asText()))
                    .hasSizeGreaterThan(1);
        }

        @Test
        @DisplayName("CSRF 토큰 없는 쓰기 요청(403)도 접근 로그를 남긴다")
        void missingCsrf(CapturedOutput output) throws Exception {
            // given
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/logout"))
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .build();

            // when
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            // then
            assertThat(response.statusCode()).isEqualTo(403);
            assertAccessLog(onlyAccessLog(output, response), "POST", 403);
        }

        @Test
        @DisplayName("서버 오류(500)는 ERROR 접근 로그로 남는다")
        void serverError(CapturedOutput output) throws Exception {
            // when
            HttpResponse<String> response = send("GET", FAILURE_PATH, null, cookie);

            // then
            assertThat(response.statusCode()).isEqualTo(500);
            JsonNode log = onlyAccessLog(output, response);
            assertAccessLog(log, "GET", 500);
            assertThat(at(log, "http.route").asText()).isEqualTo(FAILURE_PATH);
        }
    }
}
