package com.example.ERD_generator.feedback;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ERD_generator.feedback.domain.ContactEmail;
import com.example.ERD_generator.feedback.domain.Feedback;
import com.example.ERD_generator.feedback.domain.FeedbackContent;
import com.example.ERD_generator.feedback.domain.FeedbackMessage;
import com.example.ERD_generator.feedback.domain.FeedbackType;
import com.example.ERD_generator.support.AbstractIntegrationTest;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("의견 저장과 다시 읽기")
class FeedbackPersistenceIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private FeedbackRepository feedbackRepository;

    @Test
    @DisplayName("값이 없는 항목은 DB에서 다시 읽어도 값이 없는 상태로 남는다")
    void keepsAbsentValuesAfterReload() {
        // given
        Feedback saved = feedbackRepository.save(Feedback.submit(new FeedbackContent(
                FeedbackType.PAGE, " ", null, "/docs/quick-start", null, null, true
        ), Instant.now()));

        // when
        Feedback reloaded = feedbackRepository.findById(saved.getId()).orElseThrow();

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
        Feedback saved = feedbackRepository.save(Feedback.submit(new FeedbackContent(
                FeedbackType.BUG, "SQL tab is empty", "user@example.com", "/index", "Mozilla/5.0", "0.3.0", null
        ), Instant.now()));

        // when
        Feedback reloaded = feedbackRepository.findById(saved.getId()).orElseThrow();

        // then
        assertThat(reloaded.getMessage()).isEqualTo(FeedbackMessage.from("SQL tab is empty"));
        assertThat(reloaded.getContactEmail()).isEqualTo(ContactEmail.from("user@example.com"));
        assertThat(reloaded.pendingMail(null).orElseThrow().body())
                .contains("브라우저: Mozilla/5.0")
                .contains("앱 버전: 0.3.0");
    }
}
