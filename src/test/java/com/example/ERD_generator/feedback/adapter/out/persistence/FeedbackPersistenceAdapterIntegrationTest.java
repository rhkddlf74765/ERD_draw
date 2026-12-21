package com.example.ERD_generator.feedback.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.example.ERD_generator.feedback.application.port.out.FeedbackStore;
import com.example.ERD_generator.feedback.domain.ContactEmail;
import com.example.ERD_generator.feedback.domain.Feedback;
import com.example.ERD_generator.feedback.domain.FeedbackContent;
import com.example.ERD_generator.feedback.domain.FeedbackMessage;
import com.example.ERD_generator.feedback.domain.FeedbackSender;
import com.example.ERD_generator.feedback.domain.FeedbackSnapshot;
import com.example.ERD_generator.feedback.domain.FeedbackType;
import com.example.ERD_generator.support.AbstractIntegrationTest;
import com.example.ERD_generator.user.Role;
import com.example.ERD_generator.user.User;
import com.example.ERD_generator.user.UserRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("의견 저장소 어댑터")
class FeedbackPersistenceAdapterIntegrationTest extends AbstractIntegrationTest {

    private static final FeedbackSender GUEST = FeedbackSender.from(null);

    @Autowired
    private FeedbackStore feedbackStore;

    @Autowired
    private UserRepository userRepository;

    /**
     * 의견을 보낼 회원을 만든다. 테스트끼리 이메일이 겹치지 않게 한다.
     *
     * @return 회원 번호
     */
    private Long newMember() {
        return userRepository.save(User.builder()
                .email("feedback-" + UUID.randomUUID() + "@example.com")
                .password("password")
                .name("feedback-test")
                .role(Role.USER)
                .build()).getId();
    }

    /**
     * 회원이 보낸 버그 의견을 저장한다.
     *
     * @param userId 보낸 회원 번호
     * @return 의견 번호
     */
    private Long saveMemberFeedback(Long userId) {
        return feedbackStore.save(Feedback.submit(new FeedbackContent(
                FeedbackType.BUG, "SQL tab is empty", null, "/index", null, null, null
        ), FeedbackSender.from(userId), Instant.now()));
    }

    @Test
    @DisplayName("회원이 보낸 의견은 다시 읽어도 보낸 회원 번호가 남는다")
    void keepsSender() {
        // given
        Long userId = newMember();

        // when
        Feedback reloaded = feedbackStore.findById(saveMemberFeedback(userId)).orElseThrow();

        // then
        assertThat(reloaded.getSender()).isEqualTo(FeedbackSender.from(userId));
    }

    @Test
    @DisplayName("보낸 회원이 탈퇴해도 의견은 남고 비회원이 보낸 것으로 읽힌다")
    void keepsFeedbackWhenMemberLeaves() {
        // given
        Long userId = newMember();
        Long feedbackId = saveMemberFeedback(userId);

        // when
        userRepository.deleteById(userId);

        // then
        assertThat(feedbackStore.findById(feedbackId)).isPresent()
                .get().extracting(Feedback::getSender).isEqualTo(GUEST);
    }

    /**
     * 값이 모두 있는 버그 의견을 만든다.
     *
     * @return 저장 전 의견
     */
    private static Feedback bugReport() {
        return Feedback.submit(new FeedbackContent(
                FeedbackType.BUG, "SQL tab is empty", "user@example.com", "/index", "Mozilla/5.0", "0.3.0", null
        ), GUEST, Instant.now());
    }

    /** DB가 마이크로초까지 저장하므로 비교할 시각도 마이크로초로 맞춘다 */
    private static final Instant RECEIVED_AT = Instant.parse("2026-12-22T01:02:03.123456Z");

    /**
     * 값이 채워진 정도가 다른 의견 내용들. 모두 비어 있는 의견은 규칙상 만들 수 없어(종류, 페이지 주소, PAGE의 Yes/No가 필수)
     * 필수 값만 있는 의견을 가장 빈 경우로 쓴다.
     *
     * @return 이름과 의견 내용
     */
    private static Stream<Arguments> filledToDifferentDegrees() {
        return Stream.of(
                Arguments.of("필수 값만 있는", new FeedbackContent(
                        FeedbackType.PAGE, null, null, "/docs/quick-start", null, null, true)),
                Arguments.of("일부가 빈", new FeedbackContent(
                        FeedbackType.QUESTION, "How do I add an index?", " ", "/index", "Mozilla/5.0", null, null)),
                Arguments.of("모두 찬", new FeedbackContent(
                        FeedbackType.PAGE, "Example is outdated", "user@example.com", "/docs/dsl",
                        "Mozilla/5.0", "0.3.0", false))
        );
    }

    @ParameterizedTest(name = "{0} 의견")
    @MethodSource("filledToDifferentDegrees")
    @DisplayName("값이 채워진 정도와 상관없이 저장하고 다시 읽으면 같은 상태이고 모든 항목을 오류 없이 읽을 수 있다")
    void reloadsEveryFieldWithoutError(String name, FeedbackContent content) {
        // given
        Feedback submitted = Feedback.submit(content, GUEST, RECEIVED_AT);
        FeedbackSnapshot before = submitted.snapshot();

        // when
        Long id = feedbackStore.save(submitted);
        Feedback reloaded = feedbackStore.findById(id).orElseThrow();

        // then
        assertThat(reloaded.snapshot()).isEqualTo(new FeedbackSnapshot(
                id, before.type(), before.message(), before.contactEmail(), before.pageUrl(),
                before.userAgent(), before.appVersion(), before.userId(), before.helpful(), before.createdAt(), before.notifiedAt()));
        assertThatCode(() -> readEveryField(reloaded)).doesNotThrowAnyException();
    }

    /**
     * 화면·메일·저장소가 의견에서 읽는 모든 항목을 한 번씩 읽는다. 값이 없는 항목이 null로 남아 있으면 여기서 NPE가 난다.
     *
     * @param feedback 다시 읽은 의견
     */
    private static void readEveryField(Feedback feedback) {
        feedback.getId().longValue();
        feedback.getType().name();
        feedback.getMessage().isEmpty();
        feedback.getMessage().valueOr("").length();
        feedback.getContactEmail().valueOr("").length();
        feedback.getPageUrl().value().length();
        feedback.getClientInfo().userAgentOr("").length();
        feedback.getClientInfo().appVersionOr("").length();
        feedback.getCreatedAt().toEpochMilli();
        feedback.isNotified();
        feedback.pendingMail(null).orElseThrow().body().length();
        feedback.snapshot();
    }

    @Test
    @DisplayName("값이 없는 항목은 DB에서 다시 읽어도 값이 없는 상태로 남는다")
    void keepsAbsentValuesAfterReload() {
        // given
        Long id = feedbackStore.save(Feedback.submit(new FeedbackContent(
                FeedbackType.PAGE, " ", null, "/docs/quick-start", null, null, true
        ), GUEST, Instant.now()));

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
