package com.example.ERD_generator.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.user.Role;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * 실제 서버로 에러 디스패치까지 거친 응답을 검증한다. MockMvc는 {@code /error}로 다시 디스패치하지 않아 이 경로를 볼 수 없다.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("인증 오류 응답")
class AuthErrorDispatchIntegrationTest extends AbstractIntegrationTest {

    // 기본 설정이 redirect를 따라가지 않아 302를 그대로 관찰할 수 있다
    private final HttpClient client = HttpClient.newHttpClient();

    private static final String CSRF_TOKEN = "test-csrf-token";

    @LocalServerPort
    private int port;

    @Autowired
    private JwtProvider jwtProvider;

    /**
     * 본문과 올바른 CSRF 토큰이 있는 요청을 실제 서버로 보낸다.
     *
     * @param method HTTP 메서드
     * @param path   요청 경로
     * @param cookie Cookie 헤더 값. 없으면 null
     * @return 응답 상태 코드
     * @throws Exception 요청에 실패한 경우
     */
    private int send(String method, String path, String cookie) throws Exception {
        String cookies = "XSRF-TOKEN=" + CSRF_TOKEN;
        if (cookie != null) {
            cookies = cookies + "; " + cookie;
        }
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .header("X-XSRF-TOKEN", CSRF_TOKEN)
                .header("Cookie", cookies)
                .method(method, HttpRequest.BodyPublishers.ofString("{}"))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"POST", "PUT", "PATCH", "DELETE"})
    @DisplayName("Access 토큰 없는 쓰기 요청은 로그인 redirect가 아니라 401을 받는다")
    void anonymousWriteGets401(String method) throws Exception {
        // when
        int status = send(method, "/api/workspaces", null);

        // then
        assertThat(status).isEqualTo(401);
    }

    @Test
    @DisplayName("CSRF 토큰 없는 쓰기 요청은 로그인 redirect가 아니라 403을 받는다")
    void missingCsrfGets403() throws Exception {
        // given
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/logout"))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        // when
        int status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();

        // then
        assertThat(status).isEqualTo(403);
    }

    @Test
    @DisplayName("인증된 요청의 오류 상태는 에러 디스패치 후에도 유지된다")
    void authenticatedErrorKeepsStatus() throws Exception {
        // given
        String accessToken = jwtProvider.createAccessToken(1L, Role.USER);

        // when
        int status = send("PATCH", "/api/auth/me", "AUTH_TOKEN=" + accessToken);

        // then
        assertThat(status).isEqualTo(405);
    }
}
