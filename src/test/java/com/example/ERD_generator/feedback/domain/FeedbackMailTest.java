package com.example.ERD_generator.feedback.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ERD_generator.support.UnitTest;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@UnitTest
@DisplayName("의견 알림 메일")
class FeedbackMailTest {

    private static final Instant NOW = Instant.parse("2026-12-19T03:00:00Z");
    private static final String PREFIX = "[test] erd-draw feedback mail";
    /** {@link #savedFeedback}가 만드는 의견을 보낸 회원 번호 */
    private static final long MEMBER_ID = 42L;

    /**
     * 저장된 것처럼 번호를 붙인 의견을 만든다. 번호는 저장소가 정하므로, 저장소처럼 상태에 번호를 붙여 되살린다.
     *
     * @param id      의견 번호
     * @param message 내용
     * @return 저장된 의견
     */
    private static Feedback savedFeedback(Long id, String message) {
        FeedbackSnapshot submitted = Feedback.submit(new FeedbackContent(
                FeedbackType.BUG, message, "user@example.com", "/docs/quick-start", "Mozilla/5.0", null, null
        ), FeedbackSender.from(MEMBER_ID), NOW).snapshot();
        return Feedback.restore(new FeedbackSnapshot(
                id,
                submitted.type(),
                submitted.message(),
                submitted.contactEmail(),
                submitted.pageUrl(),
                submitted.userAgent(),
                submitted.appVersion(),
                submitted.userId(),
                submitted.helpful(),
                submitted.createdAt(),
                submitted.notifiedAt()
        ));
    }

    @Nested
    @DisplayName("제목")
    class Subject {

        @Test
        @DisplayName("제목은 접두어와 종류, 번호로만 만든다")
        void usesPrefixTypeAndId() {
            // given
            Feedback feedback = savedFeedback(12L, "Subject: injected");

            // when
            FeedbackMail mail = feedback.pendingMail(PREFIX).orElseThrow();

            // then
            assertThat(mail.subject()).isEqualTo("[test] erd-draw feedback mail (BUG #12)");
        }

        @Test
        @DisplayName("접두어의 줄바꿈은 공백으로 바뀌어 제목이 한 줄로 유지된다")
        void flattensPrefixLineBreaks() {
            // given
            Feedback feedback = savedFeedback(3L, "message");

            // when
            FeedbackMail mail = feedback.pendingMail("[erd]\r\nBcc: x@example.com").orElseThrow();

            // then
            assertThat(mail.subject()).isEqualTo("[erd] Bcc: x@example.com (BUG #3)");
        }

        @Test
        @DisplayName("접두어가 비어 있으면 기본 접두어를 쓴다")
        void usesDefaultPrefix() {
            // given
            Feedback feedback = savedFeedback(5L, "message");

            // when
            FeedbackMail mail = feedback.pendingMail("  ").orElseThrow();

            // then
            assertThat(mail.subject()).isEqualTo("[erd-draw] feedback (BUG #5)");
        }

        @Test
        @DisplayName("접두어를 설정하지 않으면 기본 접두어를 쓴다")
        void usesDefaultPrefixWhenMissing() {
            // given
            Feedback feedback = savedFeedback(6L, "message");

            // when
            FeedbackMail mail = feedback.pendingMail(null).orElseThrow();

            // then
            assertThat(mail.subject()).isEqualTo("[erd-draw] feedback (BUG #6)");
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
            Feedback feedback = savedFeedback(7L, "SQL panel is empty");

            // when
            FeedbackMail mail = feedback.pendingMail(PREFIX).orElseThrow();

            // then
            assertThat(mail.body())
                    .contains("SQL panel is empty")
                    .contains("user@example.com")
                    .contains("/docs/quick-start");
        }

        @Test
        @DisplayName("회원이 보낸 의견은 본문에 회원 번호가 들어간다")
        void containsMemberId() {
            // given
            Feedback feedback = savedFeedback(8L, "message");

            // when
            FeedbackMail mail = feedback.pendingMail(PREFIX).orElseThrow();

            // then
            assertThat(mail.body()).contains("보낸 사람: 회원 #42");
        }

        @Test
        @DisplayName("비회원이 보낸 의견은 본문에 비회원으로 들어간다")
        void marksGuest() {
            // given
            FeedbackSnapshot member = savedFeedback(10L, "message").snapshot();
            Feedback guest = Feedback.restore(new FeedbackSnapshot(
                    member.id(), member.type(), member.message(), member.contactEmail(), member.pageUrl(),
                    member.userAgent(), member.appVersion(), null, member.helpful(), member.createdAt(),
                    member.notifiedAt()));

            // when
            FeedbackMail mail = guest.pendingMail(PREFIX).orElseThrow();

            // then
            assertThat(mail.body()).contains("보낸 사람: 비회원");
        }
    }

    @Nested
    @DisplayName("보낼지 여부")
    class Pending {

        @Test
        @DisplayName("이미 알린 의견은 보낼 메일이 없다")
        void nothingWhenNotified() {
            // given
            Feedback feedback = savedFeedback(9L, "message");
            feedback.markNotified(NOW);

            // when & then
            assertThat(feedback.pendingMail(PREFIX)).isEmpty();
        }

        @Test
        @DisplayName("저장하지 않아 번호가 없는 의견으로는 메일을 만들 수 없다")
        void rejectsUnsavedFeedback() {
            // given
            Feedback feedback = Feedback.submit(new FeedbackContent(
                    FeedbackType.IDEA, "message", null, "/feedback", null, null, null
            ), FeedbackSender.from(null), NOW);

            // when & then
            assertThatThrownBy(() -> feedback.pendingMail(PREFIX))
                    .isInstanceOf(IllegalStateException.class);
        }
    }
}
