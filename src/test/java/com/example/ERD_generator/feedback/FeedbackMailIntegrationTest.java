package com.example.ERD_generator.feedback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.example.ERD_generator.feedback.application.port.in.SubmitFeedbackUseCase;
import com.example.ERD_generator.feedback.application.port.out.FeedbackStore;
import com.example.ERD_generator.feedback.domain.Feedback;
import com.example.ERD_generator.feedback.domain.FeedbackContent;
import com.example.ERD_generator.feedback.domain.FeedbackSender;
import com.example.ERD_generator.feedback.domain.FeedbackType;
import com.example.ERD_generator.support.AbstractIntegrationTest;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

@DisplayName("의견 알림 메일 발송")
@TestPropertySource(properties = {
        "app.feedback.mail.enabled=true",
        "app.feedback.mail.to=owner@example.com",
        "app.feedback.mail.from=sender@example.com",
        "app.feedback.mail.subject-prefix=[test] erd-draw feedback mail",
        "app.feedback.mail.max-per-hour=2"
})
class FeedbackMailIntegrationTest extends AbstractIntegrationTest {

    private static final String MAIL_LIMIT_KEY = "auth:rate:feedback-mail";
    private static final long WAIT_MILLIS = 5_000;
    private static final long QUIET_MILLIS = 1_000;

    @MockitoBean
    private JavaMailSender mailSender;

    @Autowired
    private SubmitFeedbackUseCase submitFeedback;

    @Autowired
    private FeedbackStore feedbackStore;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private TransactionTemplate transactionTemplate;

    /**
     * 테스트끼리 시간당 메일 수가 이어지지 않도록 집계를 지운다.
     */
    @BeforeEach
    void clearMailLimit() {
        redisTemplate.delete(MAIL_LIMIT_KEY);
    }

    /**
     * 테스트마다 다른 IP로 버그 의견 하나를 저장한다. IP별 보내기 제한에 걸리지 않게 하기 위해서다.
     *
     * @return 저장한 의견 번호
     */
    private Long submitBugReport() {
        FeedbackContent content = new FeedbackContent(
                FeedbackType.BUG, "SQL panel is empty " + UUID.randomUUID(), null, "/index", null, null, null
        );
        return submitFeedback.submit(content, FeedbackSender.from(null), "10.20." + UUID.randomUUID());
    }

    /**
     * 다른 스레드가 알린 시각을 기록할 때까지 기다린다.
     *
     * @param feedbackId 의견 번호
     * @return 알린 시각. 기다리는 동안 기록되지 않으면 null
     * @throws InterruptedException 기다리는 중 중단된 경우
     */
    private Instant awaitNotifiedAt(Long feedbackId) throws InterruptedException {
        Instant deadline = Instant.now().plus(Duration.ofMillis(WAIT_MILLIS));
        while (Instant.now().isBefore(deadline)) {
            Instant notifiedAt = feedbackStore.findById(feedbackId).orElseThrow().getNotifiedAt();
            if (notifiedAt != null) {
                return notifiedAt;
            }
            Thread.sleep(50);
        }
        return null;
    }

    @Test
    @DisplayName("의견을 저장하면 커밋 뒤 운영자에게 메일을 보내고 알린 시각을 기록한다")
    void sendsMailAfterCommit() throws InterruptedException {
        // when
        Long feedbackId = submitBugReport();

        // then
        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, timeout(WAIT_MILLIS)).send(sent.capture());
        assertThat(sent.getValue().getTo()).containsExactly("owner@example.com");
        assertThat(sent.getValue().getSubject()).isEqualTo("[test] erd-draw feedback mail (BUG #" + feedbackId + ")");
        assertThat(awaitNotifiedAt(feedbackId)).isNotNull();
    }

    @Test
    @DisplayName("저장이 롤백되면 메일을 보내지 않는다")
    void noMailWhenRolledBack() {
        // when
        transactionTemplate.executeWithoutResult(status -> {
            submitBugReport();
            status.setRollbackOnly();
        });

        // then
        verify(mailSender, after(QUIET_MILLIS).never()).send(any(SimpleMailMessage.class));
    }

    @Test
    @DisplayName("시간당 상한을 넘은 의견은 저장되지만 메일은 보내지 않는다")
    void skipsMailOverHourlyLimit() {
        // when
        List<Long> feedbackIds = List.of(submitBugReport(), submitBugReport(), submitBugReport());

        // then
        // 메일은 다른 스레드에서 동시에 처리되므로 어느 의견이 상한에 걸릴지는 정해지지 않는다. 하나만 걸리면 된다
        verify(mailSender, after(QUIET_MILLIS).times(2)).send(any(SimpleMailMessage.class));
        List<Feedback> saved = feedbackIds.stream().map(id -> feedbackStore.findById(id).orElseThrow()).toList();
        assertThat(saved).filteredOn(feedback -> feedback.getNotifiedAt() == null).hasSize(1);
    }

    @Test
    @DisplayName("메일 발송에 실패하면 의견은 남고 알린 시각은 비어 있다")
    void keepsFeedbackWhenMailFails() {
        // given
        doThrow(new MailSendException("smtp down")).when(mailSender).send(any(SimpleMailMessage.class));

        // when
        Long feedbackId = submitBugReport();

        // then
        verify(mailSender, timeout(WAIT_MILLIS).times(1)).send(any(SimpleMailMessage.class));
        verify(mailSender, after(QUIET_MILLIS).times(1)).send(any(SimpleMailMessage.class));
        assertThat(feedbackStore.findById(feedbackId)).isPresent()
                .get().extracting(Feedback::getNotifiedAt).isNull();
    }
}
