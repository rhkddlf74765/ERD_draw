package com.example.ERD_generator.auth;

import static com.example.ERD_generator.auth.AuthTokenFlowIntegrationTest.csrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * 실제 보안 필터 체인, CSRF 검사, Thymeleaf 렌더링을 거쳐 로그인 뒤 돌아갈 경로(returnTo)가
 * 로그인 화면, 로그인 처리, 서버가 막는 화면 요청에서 이어지는지 검증한다.
 */
@DisplayName("로그인 뒤 돌아갈 경로 흐름")
class LoginReturnToIntegrationTest extends AbstractIntegrationTest {

    private static final String ACCESS = "AUTH_TOKEN";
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
        String email = "return-" + UUID.randomUUID() + "@example.com";
        int status = mockMvc.perform(post("/api/auth/signup").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Tester\",\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andReturn().getResponse().getStatus();
        assertThat(status).isEqualTo(200);
        return email;
    }

    /**
     * returnTo를 담아 폼 로그인을 보낸다.
     *
     * @param email    이메일
     * @param password 비밀번호
     * @param returnTo 돌아갈 경로
     * @return 응답
     * @throws Exception 요청 실패
     */
    private MockHttpServletResponse login(String email, String password, String returnTo) throws Exception {
        return mockMvc.perform(post("/login").with(csrf())
                        .param("email", email)
                        .param("password", password)
                        .param("returnTo", returnTo))
                .andReturn().getResponse();
    }

    @Nested
    @DisplayName("로그인 화면")
    class LoginPage {

        @Test
        @DisplayName("로그인 폼의 숨은 입력과 회원가입 링크에 returnTo를 담는다")
        void rendersReturnTo() throws Exception {
            // when
            String page = mockMvc.perform(get("/login").param("returnTo", "/workspace/select?start=practice"))
                    .andReturn().getResponse().getContentAsString();

            // then
            assertThat(page)
                    .contains("name=\"returnTo\" value=\"/workspace/select?start=practice\"")
                    .contains("href=\"/signup?returnTo=/workspace/select?start%3Dpractice\"");
        }

        @Test
        @DisplayName("다른 사이트 주소는 숨은 입력에 기본 경로로 담는다")
        void rendersDefaultForExternal() throws Exception {
            // when
            String page = mockMvc.perform(get("/login").param("returnTo", "https://evil.example"))
                    .andReturn().getResponse().getContentAsString();

            // then
            assertThat(page)
                    .contains("name=\"returnTo\" value=\"/workspace/select\"")
                    .doesNotContain("evil.example");
        }

        @Test
        @DisplayName("이미 로그인했으면 로그인 화면 대신 returnTo로 보낸다")
        void redirectsSignedInUser() throws Exception {
            // given
            String email = signup();
            String access = login(email, PASSWORD, "/").getCookie(ACCESS).getValue();

            // when
            MockHttpServletResponse response = mockMvc.perform(get("/login")
                            .param("returnTo", "/index")
                            .cookie(new Cookie(ACCESS, access)))
                    .andReturn().getResponse();

            // then
            assertThat(response.getRedirectedUrl()).isEqualTo("/index");
        }
    }

    @Nested
    @DisplayName("로그인 처리")
    class LoginSubmit {

        @Test
        @DisplayName("로그인에 성공하면 returnTo로 이동한다")
        void redirectsToReturnTo() throws Exception {
            // given
            String email = signup();

            // when
            MockHttpServletResponse response = login(email, PASSWORD, "/workspace/select?start=practice");

            // then
            assertThat(response.getRedirectedUrl()).isEqualTo("/workspace/select?start=practice");
        }

        @Test
        @DisplayName("로그인에 실패하면 returnTo를 붙여 로그인 화면으로 돌아간다")
        void keepsReturnToOnFailure() throws Exception {
            // given
            String email = signup();

            // when
            MockHttpServletResponse response = login(email, "wrong-password", "/index");

            // then
            assertThat(response.getRedirectedUrl()).isEqualTo("/login?error&returnTo=/index");
        }

        @Test
        @DisplayName("실패 한도에 도달해 로그인 화면을 바로 보일 때도 숨은 입력에 returnTo를 담는다")
        void keepsReturnToWhenLimited() throws Exception {
            // given
            String email = signup();
            for (int i = 0; i < MAX_ATTEMPTS; i++) {
                login(email, "wrong-password", "/index");
            }

            // when
            MockHttpServletResponse response = login(email, "wrong-password", "/index");

            // then
            assertThat(response.getStatus()).isEqualTo(429);
            assertThat(response.getContentAsString()).contains("name=\"returnTo\" value=\"/index\"");
        }
    }

    @Nested
    @DisplayName("서버가 막는 화면")
    class ProtectedPage {

        @Test
        @DisplayName("로그인 없이 보호된 화면을 요청하면 요청 경로를 returnTo로 붙여 로그인 화면으로 보낸다")
        void redirectsWithRequestedPath() throws Exception {
            // when
            MockHttpServletResponse response = mockMvc.perform(get("/workspace/3?tab=sql"))
                    .andReturn().getResponse();

            // then
            assertThat(response.getRedirectedUrl()).isEqualTo("/login?returnTo=/workspace/3?tab%3Dsql");
        }
    }
}
