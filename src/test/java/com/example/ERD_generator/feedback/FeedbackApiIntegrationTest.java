package com.example.ERD_generator.feedback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.example.ERD_generator.feedback.adapter.out.persistence.FeedbackJpaRepository;
import com.example.ERD_generator.auth.JwtProvider;
import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@DisplayName("의견 보내기 API")
class FeedbackApiIntegrationTest extends AbstractIntegrationTest {

    /** 브라우저의 httpClient처럼 같은 값을 CSRF 쿠키와 헤더에 넣는다 */
    private static final String CSRF_TOKEN = "test-csrf-token";

    private static final String BUG_REPORT = """
            {"type":"bug","message":"SQL tab is empty","email":null,
             "pageUrl":"/index","userAgent":"Mozilla/5.0","appVersion":null}
            """;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter securityFilterChain;

    @Autowired
    private FeedbackJpaRepository feedbackRepository;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private MockMvc mockMvc;

    /** 테스트마다 다른 IP로 보내, Redis에 남은 다른 테스트의 횟수가 영향을 주지 않게 한다 */
    private String clientIp;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilterChain).build();
        clientIp = "10.9." + (UUID.randomUUID().hashCode() & 0xff) + "." + (UUID.randomUUID().hashCode() & 0xff);
    }

    /**
     * 로그인하지 않은 브라우저가 보내는 것과 같은 의견 요청을 만든다(CSRF 쿠키·헤더 포함, 로그인 토큰 없음).
     *
     * @param body 요청 본문
     * @return 요청 빌더
     */
    private MockHttpServletRequestBuilder anonymousFeedback(String body) {
        return post("/api/feedback")
                .cookie(new Cookie("XSRF-TOKEN", CSRF_TOKEN))
                .header("X-XSRF-TOKEN", CSRF_TOKEN)
                .with(request -> {
                    request.setRemoteAddr(clientIp);
                    return request;
                })
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    @Test
    @DisplayName("로그인하지 않아도 의견을 보내면 204로 응답하고 저장된다")
    void anonymousFeedbackIsStored() throws Exception {
        // given
        long before = feedbackRepository.count();

        // when
        int status = mockMvc.perform(anonymousFeedback(BUG_REPORT)).andReturn().getResponse().getStatus();

        // then
        assertThat(status).isEqualTo(204);
        assertThat(feedbackRepository.count()).isEqualTo(before + 1);
    }

    @Test
    @DisplayName("로그인한 회원이 보낸 의견에는 보낸 회원 번호가 남는다")
    void recordsMemberSender() throws Exception {
        // given
        Long userId = userRepository.save(User.builder()
                .email("feedback-api-" + UUID.randomUUID() + "@example.com")
                .password("password")
                .name("feedback-api-test")
                .role(Role.USER)
                .build()).getId();
        String message = "member feedback " + UUID.randomUUID();
        String body = """
                {"type":"bug","message":"%s","pageUrl":"/index"}
                """.formatted(message);

        // when
        int status = mockMvc.perform(anonymousFeedback(body)
                        .cookie(new Cookie("AUTH_TOKEN", jwtProvider.createAccessToken(userId, Role.USER))))
                .andReturn().getResponse().getStatus();

        // then
        assertThat(status).isEqualTo(204);
        assertThat(jdbcTemplate.queryForObject(
                "select user_id from feedback where message = ?", Long.class, message)).isEqualTo(userId);
    }

    @Test
    @DisplayName("로그인하지 않고 보낸 의견에는 회원 번호가 없다")
    void guestHasNoSender() throws Exception {
        // given
        String message = "guest feedback " + UUID.randomUUID();
        String body = """
                {"type":"bug","message":"%s","pageUrl":"/index"}
                """.formatted(message);

        // when
        int status = mockMvc.perform(anonymousFeedback(body)).andReturn().getResponse().getStatus();

        // then
        assertThat(status).isEqualTo(204);
        assertThat(jdbcTemplate.queryForObject(
                "select user_id from feedback where message = ?", Long.class, message)).isNull();
    }

    @Test
    @DisplayName("CSRF 토큰 없이 보내면 거부되고 저장되지 않는다")
    void feedbackWithoutCsrfTokenIsRejected() throws Exception {
        // given
        long before = feedbackRepository.count();

        // when
        int status = mockMvc.perform(post("/api/feedback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BUG_REPORT))
                .andReturn().getResponse().getStatus();

        // then
        assertThat(status).isEqualTo(403);
        assertThat(feedbackRepository.count()).isEqualTo(before);
    }

    @Test
    @DisplayName("알 수 없는 종류의 의견은 400으로 응답한다")
    void unknownTypeIsBadRequest() throws Exception {
        // when
        int status = mockMvc.perform(anonymousFeedback("""
                        {"type":"spam","message":"hello","pageUrl":"/docs"}
                        """))
                .andReturn().getResponse().getStatus();

        // then
        assertThat(status).isEqualTo(400);
    }

    @Test
    @DisplayName("같은 IP가 10분 안에 10번을 넘게 보내면 429와 Retry-After로 응답한다")
    void tooManyFeedbackFromSameIpIsLimited() throws Exception {
        // given
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(anonymousFeedback(BUG_REPORT));
        }

        // when
        MockHttpServletResponse response = mockMvc.perform(anonymousFeedback(BUG_REPORT)).andReturn().getResponse();

        // then
        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader("Retry-After")).isNotBlank();
    }

    /**
     * 항목마다 규칙 하나만 어긴 요청 본문. 나머지 항목은 유효하다.
     *
     * @return 어긴 규칙과 요청 본문
     */
    private static Stream<Arguments> invalidRequests() {
        String longMessage = "a".repeat(5001);
        String longEmail = "a".repeat(250) + "@example.com";
        String longPageUrl = "/" + "a".repeat(2048);
        return Stream.of(
                Arguments.of("종류가 없다", """
                        {"message":"hello","pageUrl":"/index"}"""),
                Arguments.of("종류를 알 수 없다", """
                        {"type":"spam","message":"hello","pageUrl":"/index"}"""),
                Arguments.of("PAGE가 아닌데 내용이 없다", """
                        {"type":"bug","message":"  ","pageUrl":"/index"}"""),
                Arguments.of("내용이 5000자를 넘는다", """
                        {"type":"bug","message":"%s","pageUrl":"/index"}""".formatted(longMessage)),
                Arguments.of("이메일 형식이 틀렸다", """
                        {"type":"bug","message":"hello","email":"not-an-email","pageUrl":"/index"}"""),
                Arguments.of("이메일이 254자를 넘는다", """
                        {"type":"bug","message":"hello","email":"%s","pageUrl":"/index"}""".formatted(longEmail)),
                Arguments.of("페이지 주소가 없다", """
                        {"type":"bug","message":"hello"}"""),
                Arguments.of("페이지 주소가 2048자를 넘는다", """
                        {"type":"bug","message":"hello","pageUrl":"%s"}""".formatted(longPageUrl)),
                Arguments.of("PAGE인데 Yes/No가 없다", """
                        {"type":"page","pageUrl":"/docs"}"""),
                Arguments.of("PAGE가 아닌데 Yes/No가 있다", """
                        {"type":"bug","message":"hello","pageUrl":"/index","helpful":true}"""),
                Arguments.of("본문이 JSON이 아니다", """
                        {"type":"bug","message":""")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRequests")
    @DisplayName("규칙을 어긴 의견은 400으로 응답하고 저장하지 않는다")
    void rejectsInvalidFeedback(String rule, String body) throws Exception {
        // given
        long before = feedbackRepository.count();

        // when
        int status = mockMvc.perform(anonymousFeedback(body)).andReturn().getResponse().getStatus();

        // then
        assertThat(status).isEqualTo(400);
        assertThat(feedbackRepository.count()).isEqualTo(before);
    }

    @Test
    @DisplayName("브라우저 정보와 앱 버전은 너무 길어도 거부하지 않고 잘라서 저장한다")
    void acceptsTooLongClientInfo() throws Exception {
        // given
        long before = feedbackRepository.count();
        String body = """
                {"type":"bug","message":"hello","pageUrl":"/index","userAgent":"%s","appVersion":"%s"}
                """.formatted("u".repeat(600), "v".repeat(60));

        // when
        int status = mockMvc.perform(anonymousFeedback(body)).andReturn().getResponse().getStatus();

        // then
        assertThat(status).isEqualTo(204);
        assertThat(feedbackRepository.count()).isEqualTo(before + 1);
    }
}
