package com.example.ERD_generator.auth;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static com.example.ERD_generator.auth.AuthTokenFlowIntegrationTest.csrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 실제 보안 필터 체인과 Redis로 폼 로그인의 실패 제한 응답을 검증한다.
 */
@DisplayName("로그인 실패 제한 응답")
class LoginRateLimitIntegrationTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "password123";
    private static final int MAX_ATTEMPTS = 10;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter securityFilterChain;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilterChain).build();
    }

    /**
     * 테스트마다 다른 이메일로 가입해 다른 테스트의 실패 횟수와 섞이지 않게 한다.
     *
     * @return 가입한 이메일
     * @throws Exception 요청 실패
     */
    private String signup() throws Exception {
        String email = "rate-" + UUID.randomUUID() + "@example.com";
        int status = mockMvc.perform(post("/api/auth/signup").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Tester\",\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andReturn().getResponse().getStatus();
        assertThat(status).isEqualTo(200);
        return email;
    }

    /**
     * 폼 로그인을 보낸다.
     *
     * @param email    이메일
     * @param password 비밀번호
     * @return 응답
     * @throws Exception 요청 실패
     */
    private MockHttpServletResponse login(String email, String password) throws Exception {
        return mockMvc.perform(post("/login").with(csrf())
                        .param("email", email)
                        .param("password", password))
                .andReturn().getResponse();
    }

    /**
     * 한도만큼 틀린 비밀번호로 로그인해 잠근다. 잠기기 전까지는 일반 실패로 응답하는지도 확인한다.
     *
     * @param email 잠글 이메일
     * @throws Exception 요청 실패
     */
    private void exhaust(String email) throws Exception {
        for (int i = 0; i < MAX_ATTEMPTS; i++) {
            assertThat(login(email, "wrong-password").getRedirectedUrl()).isEqualTo("/login?error");
        }
    }

    @Nested
    @DisplayName("한도 도달")
    class Limited {

        @Test
        @DisplayName("한도를 넘으면 429와 다시 시도할 시간(초)으로 응답한다")
        void respondsTooManyRequests() throws Exception {
            // given
            String email = signup();
            exhaust(email);

            // when
            MockHttpServletResponse response = login(email, "wrong-password");

            // then
            assertThat(response.getStatus()).isEqualTo(429);
            assertThat(Long.parseLong(response.getHeader(HttpHeaders.RETRY_AFTER))).isBetween(1L, 600L);
        }

        @Test
        @DisplayName("잠긴 동안에는 올바른 비밀번호도 거절하고 쿠키를 발급하지 않는다")
        void rejectsCorrectPassword() throws Exception {
            // given
            String email = signup();
            exhaust(email);

            // when
            MockHttpServletResponse response = login(email, PASSWORD);

            // then
            assertThat(response.getStatus()).isEqualTo(429);
            assertThat(response.getCookie("AUTH_TOKEN")).isNull();
            assertThat(response.getCookie("REFRESH_TOKEN")).isNull();
        }

        @Test
        @DisplayName("로그인 화면에 다시 시도할 시간을 안내한다")
        void showsRetryMessage() throws Exception {
            // given
            String email = signup();
            exhaust(email);

            // when
            String page = login(email, PASSWORD).getContentAsString();

            // then
            assertThat(page).contains("too many failed attempts. try again in 10 minute(s)");
        }

        @Test
        @DisplayName("가입하지 않은 이메일도 같은 한도와 응답으로 막아 가입 여부를 드러내지 않는다")
        void limitsUnknownEmailTheSameWay() throws Exception {
            // given
            String email = "ghost-" + UUID.randomUUID() + "@example.com";
            exhaust(email);

            // when
            MockHttpServletResponse response = login(email, PASSWORD);

            // then
            assertThat(response.getStatus()).isEqualTo(429);
            assertThat(response.getHeader(HttpHeaders.RETRY_AFTER)).isNotNull();
        }
    }

    @Nested
    @DisplayName("성공 후 초기화")
    class Reset {

        @Test
        @DisplayName("한도 전에 로그인에 성공하면 실패 횟수가 처음부터 다시 센다")
        void successResetsCount() throws Exception {
            // given
            String email = signup();
            for (int i = 0; i < MAX_ATTEMPTS - 1; i++) {
                login(email, "wrong-password");
            }
            assertThat(login(email, PASSWORD).getRedirectedUrl()).isEqualTo("/workspace/select");

            // when
            for (int i = 0; i < MAX_ATTEMPTS - 1; i++) {
                login(email, "wrong-password");
            }
            MockHttpServletResponse response = login(email, PASSWORD);

            // then
            assertThat(response.getRedirectedUrl()).isEqualTo("/workspace/select");
        }
    }
}
