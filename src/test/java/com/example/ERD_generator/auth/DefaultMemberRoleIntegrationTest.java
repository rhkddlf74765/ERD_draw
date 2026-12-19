package com.example.ERD_generator.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.user.Role;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import jakarta.servlet.Filter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * 권한을 지정하지 않은 경로의 기본 권한이 회원인지 확인한다.
 * 기존 역할은 실제 서버로 들어가 보고, 회원 권한이 없는 인증 주체는 아직 토큰으로 만들 수 없어 보안 컨텍스트를 직접 실은 요청으로 확인한다.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DisplayName("기본 권한")
class DefaultMemberRoleIntegrationTest extends AbstractIntegrationTest {

    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter securityFilterChain;

    private MockMvc mockMvc;

    /**
     * 보안 필터를 거치는 MockMvc를 만든다.
     */
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilterChain).build();
    }

    /**
     * 회원 권한 없이 인증된 요청자로 GET 요청을 보낸다.
     * 무상태 설정에서 보안 필터는 요청 속성에 담긴 보안 컨텍스트를 읽으므로, 거기에 인증 정보를 직접 넣는다.
     *
     * @param path      요청 경로
     * @param authority 요청자가 가진 유일한 권한 (예: ROLE_GUEST)
     * @return 응답 상태 코드
     * @throws Exception 요청에 실패한 경우
     */
    private int getAs(String path, String authority) throws Exception {
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                "non-member", null, List.of(new SimpleGrantedAuthority(authority)));
        return mockMvc.perform(MockMvcRequestBuilders.get(path).requestAttr(
                        RequestAttributeSecurityContextRepository.DEFAULT_REQUEST_ATTR_NAME,
                        new SecurityContextImpl(authentication)))
                .andReturn().getResponse().getStatus();
    }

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
    @DisplayName("Access 토큰이 없으면 사용자 권한이 필요한 경로에 들어갈 수 없다")
    void anonymousCannotReachSharedPath() throws Exception {
        // when
        int status = get("/api/sql/dialects", null);

        // then
        assertThat(status).isEqualTo(401);
    }

    @Test
    @DisplayName("회원 권한이 없으면 권한을 지정하지 않은 경로에서 403을 받는다")
    void nonMemberIsForbiddenOnUnlistedPath() throws Exception {
        // when
        int status = getAs("/favicon.ico", "ROLE_GUEST");

        // then
        assertThat(status).isEqualTo(403);
    }
}
