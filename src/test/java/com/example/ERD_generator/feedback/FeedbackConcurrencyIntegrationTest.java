package com.example.ERD_generator.feedback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.example.ERD_generator.feedback.adapter.out.persistence.FeedbackJpaRepository;
import com.example.ERD_generator.support.AbstractIntegrationTest;
import jakarta.servlet.Filter;
import jakarta.servlet.http.Cookie;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@DisplayName("의견 동시 보내기")
@TestPropertySource(properties = {
        "app.feedback.mail.enabled=true",
        "app.feedback.mail.to=owner@example.com",
        "app.feedback.mail.from=sender@example.com",
        "app.feedback.mail.max-per-hour=100"
})
class FeedbackConcurrencyIntegrationTest extends AbstractIntegrationTest {

    private static final String CSRF_TOKEN = "test-csrf-token";
    private static final String MAIL_LIMIT_KEY = "auth:rate:feedback-mail";
    private static final long WAIT_MILLIS = 5_000;
    private static final long QUIET_MILLIS = 1_000;

    @MockitoBean
    private JavaMailSender mailSender;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter securityFilterChain;

    @Autowired
    private FeedbackJpaRepository feedbackRepository;

    @Autowired
    private StringRedisTemplate redisTemplate;

    private MockMvc mockMvc;
    private ExecutorService executor;

    /** 한 사용자가 연달아 누른 것처럼 모든 요청을 같은 IP로 보낸다. 테스트마다 IP를 바꿔 횟수가 이어지지 않게 한다 */
    private String clientIp;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilterChain).build();
        executor = Executors.newFixedThreadPool(20);
        clientIp = "10.30." + (UUID.randomUUID().hashCode() & 0xff) + "." + (UUID.randomUUID().hashCode() & 0xff);
        redisTemplate.delete(MAIL_LIMIT_KEY);
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    /**
     * 같은 의견을 여러 스레드에서 한꺼번에 보낸다. 모든 스레드가 준비된 뒤 동시에 출발한다.
     *
     * @param count 보낼 요청 수
     * @return 요청마다 받은 HTTP 상태
     * @throws Exception 요청을 보내거나 기다리다 실패한 경우
     */
    private List<Integer> sendAtOnce(int count) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Callable<Integer> click = () -> {
                start.await();
                return mockMvc.perform(post("/api/feedback")
                                .cookie(new Cookie("XSRF-TOKEN", CSRF_TOKEN))
                                .header("X-XSRF-TOKEN", CSRF_TOKEN)
                                .with(request -> {
                                    request.setRemoteAddr(clientIp);
                                    return request;
                                })
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"type":"page","pageUrl":"/docs/quick-start","helpful":true}
                                        """))
                        .andReturn().getResponse().getStatus();
            };
            results.add(executor.submit(click));
        }
        start.countDown();
        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> result : results) {
            statuses.add(result.get(30, TimeUnit.SECONDS));
        }
        return statuses;
    }

    @Test
    @DisplayName("같은 IP가 한도보다 많이 동시에 보내도 한도만큼만 저장되고, 저장된 의견만 메일이 간다")
    void limitHoldsUnderConcurrentRequests() throws Exception {
        // given
        long before = feedbackRepository.count();

        // when
        List<Integer> statuses = sendAtOnce(20);

        // then
        assertThat(statuses).containsOnly(204, 429);
        assertThat(statuses).filteredOn(status -> status == 204).hasSize(10);
        assertThat(feedbackRepository.count()).isEqualTo(before + 10);
        // 메일은 다른 스레드에서 가므로 다 갈 때까지 기다린다. 기다리지 않으면 다음 테스트의 메일 수에 섞인다
        verify(mailSender, timeout(WAIT_MILLIS).times(10)).send(any(SimpleMailMessage.class));
        verify(mailSender, after(QUIET_MILLIS).times(10)).send(any(SimpleMailMessage.class));
    }

    @Test
    @DisplayName("한도 안에서 동시에 보낸 의견은 모두 저장되고 의견마다 메일이 한 통씩 간다")
    void everyConcurrentFeedbackIsSavedAndNotifiedOnce() throws Exception {
        // given
        long before = feedbackRepository.count();

        // when
        List<Integer> statuses = sendAtOnce(5);

        // then
        assertThat(statuses).containsOnly(204);
        assertThat(feedbackRepository.count()).isEqualTo(before + 5);
        verify(mailSender, timeout(WAIT_MILLIS).times(5)).send(any(SimpleMailMessage.class));
        verify(mailSender, after(QUIET_MILLIS).times(5)).send(any(SimpleMailMessage.class));
    }
}
