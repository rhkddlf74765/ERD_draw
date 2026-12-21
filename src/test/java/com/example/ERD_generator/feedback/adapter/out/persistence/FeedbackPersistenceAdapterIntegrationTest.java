package com.example.ERD_generator.feedback.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.feedback.application.port.out.FeedbackStore;
import com.example.ERD_generator.feedback.domain.ContactEmail;
import com.example.ERD_generator.feedback.domain.Feedback;
import com.example.ERD_generator.feedback.domain.FeedbackContent;
import com.example.ERD_generator.feedback.domain.FeedbackMessage;
import com.example.ERD_generator.feedback.domain.FeedbackType;
import com.example.ERD_generator.support.AbstractIntegrationTest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("의견 저장소 어댑터")
class FeedbackPersistenceAdapterIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private FeedbackStore feedbackStore;

    /**
     * 값이 모두 있는 버그 의견을 만든다.
     *
     * @return 저장 전 의견
     */
    private static Feedback bugReport() {
        return Feedback.submit(new FeedbackContent(
                FeedbackType.BUG, "SQL tab is empty", "user@example.com", "/index", "Mozilla/5.0", "0.3.0", null
        ), Instant.now());
    }

    @Test
    @DisplayName("값이 없는 항목은 DB에서 다시 읽어도 값이 없는 상태로 남는다")
    void keepsAbsentValuesAfterReload() {
        // given
        Long id = feedbackStore.save(Feedback.submit(new FeedbackContent(
                FeedbackType.PAGE, " ", null, "/docs/quick-start", null, null, true
        ), Instant.now()));

        // when
        Feedback reloaded = feedbackStore.findById(id).orElseThrow();

        // then
        String body = reloaded.pendingMail(null).orElseThrow().body();
        assertThat(body)
                .contains("연락처: (없음)")
                .contains("브라우저: (없음)")
                .contains("앱 버전: (없음)")
                .contains("내용:\n(없음)");
    }

    @Test
    @DisplayName("값이 있는 항목은 DB에서 다시 읽어도 같은 값이다")
    void keepsValuesAfterReload() {
        // given
        Long id = feedbackStore.save(bugReport());

        // when
        Feedback reloaded = feedbackStore.findById(id).orElseThrow();

        // then
        assertThat(reloaded.getId()).isEqualTo(id);
        assertThat(reloaded.getMessage()).isEqualTo(FeedbackMessage.from("SQL tab is empty"));
        assertThat(reloaded.getContactEmail()).isEqualTo(ContactEmail.from("user@example.com"));
        assertThat(reloaded.pendingMail(null).orElseThrow().body())
                .contains("브라우저: Mozilla/5.0")
                .contains("앱 버전: 0.3.0");
    }

    @Test
    @DisplayName("알린 시각을 기록하면 다시 읽었을 때 그 시각이 있다")
    void recordsNotifiedTime() {
        // given
        Feedback feedback = feedbackStore.findById(feedbackStore.save(bugReport())).orElseThrow();
        Instant at = Instant.now().truncatedTo(ChronoUnit.MICROS);
        feedback.markNotified(at);

        // when
        feedbackStore.recordNotified(feedback);

        // then
        assertThat(feedbackStore.findById(feedback.getId()).orElseThrow().getNotifiedAt()).isEqualTo(at);
    }

    @Test
    @DisplayName("이미 알린 의견에 다른 시각을 기록해도 처음 시각이 남는다")
    void keepsFirstNotifiedTime() {
        // given
        Long id = feedbackStore.save(bugReport());
        Instant first = Instant.now().truncatedTo(ChronoUnit.MICROS);
        Feedback firstWriter = feedbackStore.findById(id).orElseThrow();
        Feedback secondWriter = feedbackStore.findById(id).orElseThrow();
        firstWriter.markNotified(first);
        secondWriter.markNotified(first.plusSeconds(5));
        feedbackStore.recordNotified(firstWriter);

        // when
        feedbackStore.recordNotified(secondWriter);

        // then
        assertThat(feedbackStore.findById(id).orElseThrow().getNotifiedAt()).isEqualTo(first);
    }
}
