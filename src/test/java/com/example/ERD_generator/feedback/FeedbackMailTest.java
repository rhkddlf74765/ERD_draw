package com.example.ERD_generator.feedback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.support.UnitTest;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

@UnitTest
@DisplayName("의견 알림 메일")
class FeedbackMailTest {

    private static final Instant NOW = Instant.parse("2026-12-19T03:00:00Z");
    private static final String PREFIX = "[test] erd-draw feedback mail";

    /**
     * 저장된 것처럼 번호를 붙인 의견을 만든다. 번호는 DB가 정하므로 테스트에서는 직접 넣는다.
     *
     * @param id      의견 번호
     * @param message 내용
     * @param dsl     첨부 DSL
     * @return 저장된 의견
     */
    private static Feedback savedFeedback(Long id, String message, String dsl) {
        Feedback feedback = Feedback.submit(new FeedbackContent(
                FeedbackType.BUG, message, "user@example.com", "/docs/quick-start", "Mozilla/5.0", null, dsl, null
        ), NOW);
        ReflectionTestUtils.setField(feedback, "id", id);
        return feedback;
    }

    @Nested
    @DisplayName("제목")
    class Subject {

        @Test
        @DisplayName("제목은 접두어와 종류, 번호로만 만든다")
        void usesPrefixTypeAndId() {
            // given
            Feedback feedback = savedFeedback(12L, "Subject: injected", null);

            // when
            FeedbackMail mail = feedback.pendingMail(PREFIX).orElseThrow();

            // then
            assertThat(mail.subject()).isEqualTo("[test] erd-draw feedback mail (BUG #12)");
        }

        @Test
        @DisplayName("접두어의 줄바꿈은 공백으로 바뀌어 제목이 한 줄로 유지된다")
        void flattensPrefixLineBreaks() {
            // given
            Feedback feedback = savedFeedback(3L, "message", null);

            // when
            FeedbackMail mail = feedback.pendingMail("[erd]\r\nBcc: x@example.com").orElseThrow();

            // then
            assertThat(mail.subject()).isEqualTo("[erd] Bcc: x@example.com (BUG #3)");
        }

        @Test
        @DisplayName("접두어가 비어 있으면 기본 접두어를 쓴다")
        void usesDefaultPrefix() {
            // given
            Feedback feedback = savedFeedback(5L, "message", null);

            // when
            FeedbackMail mail = feedback.pendingMail("  ").orElseThrow();

            // then
            assertThat(mail.subject()).isEqualTo("[erd-draw] feedback (BUG #5)");
        }

        @Test
        @DisplayName("줄바꿈이 있는 제목으로는 메일을 만들 수 없다")
        void rejectsMultilineSubject() {
            // when & then
            assertThatThrownBy(() -> new FeedbackMail("a\nb", "body"))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("본문")
    class Body {

        @Test
        @DisplayName("본문에 내용, 연락처, 페이지 주소가 들어간다")
        void containsUserValues() {
            // given
            Feedback feedback = savedFeedback(7L, "SQL panel is empty", null);

            // when
            FeedbackMail mail = feedback.pendingMail(PREFIX).orElseThrow();

            // then
            assertThat(mail.body())
                    .contains("SQL panel is empty")
                    .contains("user@example.com")
                    .contains("/docs/quick-start");
        }

        @Test
        @DisplayName("첨부 DSL이 메일 상한보다 길면 앞부분만 넣고 잘렸다고 적는다")
        void truncatesLongDsl() {
            // given
            String dsl = "E".repeat(Feedback.MAX_MAIL_DSL_LENGTH + 1);
            Feedback feedback = savedFeedback(8L, "message", dsl);

            // when
            FeedbackMail mail = feedback.pendingMail(PREFIX).orElseThrow();

            // then
            assertThat(mail.body()).doesNotContain(dsl).contains("E".repeat(Feedback.MAX_MAIL_DSL_LENGTH));
            assertThat(mail.body()).contains("전체는 DB에 있다");
        }
    }

    @Nested
    @DisplayName("보낼지 여부")
    class Pending {

        @Test
        @DisplayName("이미 알린 의견은 보낼 메일이 없다")
        void nothingWhenNotified() {
            // given
            Feedback feedback = savedFeedback(9L, "message", null);
            feedback.markNotified(NOW);

            // when & then
            assertThat(feedback.pendingMail(PREFIX)).isEmpty();
        }

        @Test
        @DisplayName("저장하지 않아 번호가 없는 의견으로는 메일을 만들 수 없다")
        void rejectsUnsavedFeedback() {
            // given
            Feedback feedback = Feedback.submit(new FeedbackContent(
                    FeedbackType.IDEA, "message", null, "/feedback", null, null, null, null
            ), NOW);

            // when & then
            assertThatThrownBy(() -> feedback.pendingMail(PREFIX))
                    .isInstanceOf(IllegalStateException.class);
        }
    }
}
