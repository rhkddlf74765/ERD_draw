package com.example.ERD_generator.feedback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.example.ERD_generator.feedback.adapter.out.persistence.FeedbackJpaRepository;
import com.example.ERD_generator.support.AbstractIntegrationTest;
import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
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
}
