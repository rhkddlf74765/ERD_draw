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
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * 권한을 지정하지 않은 경로의 기본 권한이 회원이어도 기존 역할이 그대로 들어갈 수 있는지 실제 서버로 확인한다.
 * 회원 권한이 없는 요청자(게스트)의 거절은 게스트 역할이 생기는 #48에서 검증한다.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("기본 권한")
class DefaultMemberRoleIntegrationTest extends AbstractIntegrationTest {

    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    private JwtProvider jwtProvider;

    /**
     * GET 요청을 실제 서버로 보낸다.
     *
     * @param path   요청 경로
     * @param cookie Cookie 헤더 값. 없으면 null
     * @return 응답 상태 코드
     * @throws Exception 요청에 실패한 경우
     */
    private int get(String path, String cookie) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET();
        if (cookie != null) {
            builder.header("Cookie", cookie);
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Role.class)
    @DisplayName("모든 기존 역할은 권한을 지정하지 않은 경로에 들어갈 수 있다")
    void everyRoleReachesUnlistedPath(Role role) throws Exception {
        // given
        String accessToken = jwtProvider.createAccessToken(1L, role);

        // when
        int status = get("/favicon.ico", "AUTH_TOKEN=" + accessToken);

        // then
        assertThat(status).isEqualTo(204);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(Role.class)
    @DisplayName("모든 기존 역할은 회원과 게스트가 함께 쓰는 경로에 들어갈 수 있다")
    void everyRoleReachesSharedPath(Role role) throws Exception {
        // given
        String accessToken = jwtProvider.createAccessToken(1L, role);

        // when
        int status = get("/api/sql/dialects", "AUTH_TOKEN=" + accessToken);

        // then
        assertThat(status).isEqualTo(200);
    }

    @Test
    @DisplayName("Access 토큰이 없으면 권한을 지정하지 않은 경로에 들어갈 수 없다")
    void anonymousCannotReachUnlistedPath() throws Exception {
        // when
        int status = get("/api/sql/dialects", null);

        // then
        assertThat(status).isEqualTo(401);
    }
}
