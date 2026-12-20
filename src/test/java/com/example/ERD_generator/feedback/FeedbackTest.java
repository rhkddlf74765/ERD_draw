package com.example.ERD_generator.feedback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.support.UnitTest;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("의견")
class FeedbackTest {

    private static final Instant NOW = Instant.parse("2026-12-09T03:00:00Z");

    /**
     * 규칙을 모두 지키는 의견 내용을 만든다. 테스트마다 바꿀 값만 덮어쓴다.
     *
     * @param type    의견 종류
     * @param message 내용
     * @param email   답장 이메일
     * @param helpful 문서 페이지 Yes/No
     * @return 의견 내용
     */
    private static FeedbackContent content(FeedbackType type, String message, String email, Boolean helpful) {
        return new FeedbackContent(type, message, email, "/docs/quick-start", "Mozilla/5.0", null, null, helpful);
    }

    @Nested
    @DisplayName("받기")
    class Submit {

        @Test
        @DisplayName("내용의 앞뒤 공백을 지우고 빈 이메일은 없는 값으로 저장한다")
        void normalizesBlankValues() {
            // given
            FeedbackContent content = content(FeedbackType.BUG, "  SQL is empty  ", "   ", null);

            // when
            Feedback feedback = Feedback.submit(content, NOW);

            // then
            assertThat(feedback.getMessage()).isEqualTo("SQL is empty");
            assertThat(feedback.getContactEmail()).isNull();
            assertThat(feedback.getCreatedAt()).isEqualTo(NOW);
            assertThat(feedback.isNotified()).isFalse();
        }

        @Test
        @DisplayName("문서 페이지 의견이 아니면 내용이 없을 때 거부한다")
        void rejectsMissingMessage() {
            // given
            FeedbackContent content = content(FeedbackType.IDEA, " ", null, null);

            // when & then
            assertThatThrownBy(() -> Feedback.submit(content, NOW))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("문서 페이지 의견은 Yes/No만 있으면 내용 없이도 받는다")
        void acceptsPageFeedbackWithoutMessage() {
            // given
            FeedbackContent content = content(FeedbackType.PAGE, null, null, true);

            // when
            Feedback feedback = Feedback.submit(content, NOW);

            // then
            assertThat(feedback.getHelpful()).isTrue();
        }

        @Test
        @DisplayName("문서 페이지 의견에 Yes/No가 없으면 거부한다")
        void rejectsPageFeedbackWithoutAnswer() {
            // given
            FeedbackContent content = content(FeedbackType.PAGE, "nice", null, null);

            // when & then
            assertThatThrownBy(() -> Feedback.submit(content, NOW))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("문서 페이지 의견이 아닌데 Yes/No가 있으면 거부한다")
        void rejectsAnswerOnOtherTypes() {
            // given
            FeedbackContent content = content(FeedbackType.BUG, "broken", null, false);

            // when & then
            assertThatThrownBy(() -> Feedback.submit(content, NOW))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("이메일 형식이 맞지 않으면 거부한다")
        void rejectsInvalidEmail() {
            // given
            FeedbackContent content = content(FeedbackType.QUESTION, "how?", "not-an-email", null);

            // when & then
            assertThatThrownBy(() -> Feedback.submit(content, NOW))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("내용이 5000자를 넘으면 자르지 않고 거부한다")
        void rejectsTooLongMessage() {
            // given
            FeedbackContent content = content(FeedbackType.BUG, "a".repeat(5001), null, null);

            // when & then
            assertThatThrownBy(() -> Feedback.submit(content, NOW))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("브라우저 정보가 512자를 넘으면 512자까지만 남긴다")
        void truncatesLongUserAgent() {
            // given
            FeedbackContent content = new FeedbackContent(
                    FeedbackType.BUG, "broken", null, "/docs", "u".repeat(600), null, null, null);

            // when
            Feedback feedback = Feedback.submit(content, NOW);

            // then
            assertThat(feedback.getUserAgent()).hasSize(512);
        }

        @Test
        @DisplayName("의견을 보낸 화면 주소가 없으면 거부한다")
        void rejectsMissingPageUrl() {
            // given
            FeedbackContent content = new FeedbackContent(
                    FeedbackType.BUG, "broken", null, " ", null, null, null, null);

            // when & then
            assertThatThrownBy(() -> Feedback.submit(content, NOW))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("알림 표시")
    class MarkNotified {

        @Test
        @DisplayName("이미 알린 의견은 처음 알린 시각을 유지한다")
        void keepsFirstNotifiedTime() {
            // given
            Feedback feedback = Feedback.submit(content(FeedbackType.IDEA, "dark mode", null, null), NOW);
            feedback.markNotified(NOW.plusSeconds(10));

            // when
            feedback.markNotified(NOW.plusSeconds(20));

            // then
            assertThat(feedback.getNotifiedAt()).isEqualTo(NOW.plusSeconds(10));
        }
    }
}
