package com.example.ERD_generator.feedback;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 사용자가 보낸 의견 하나. 다른 Aggregate와 잇지 않는 단독 Aggregate Root다.
 * 로그인하지 않아도 보낼 수 있어 사용자와 잇지 않고, 답장이 필요하면 사용자가 직접 적은 이메일만 남는다.
 * 생성 뒤에는 운영자에게 알렸다는 표시({@link #markNotified})만 바뀐다.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "feedback")
public class Feedback {

    static final String DEFAULT_SUBJECT_PREFIX = "[erd-draw] feedback";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FeedbackType type;

    /** 내용. 없으면 null(PAGE 의견만 없을 수 있다) */
    @Embedded
    private FeedbackMessage message;

    /** 답장받을 이메일. 적지 않았으면 null */
    @Embedded
    private ContactEmail contactEmail;

    /** 의견을 보낸 화면 주소 */
    @Embedded
    private PageUrl pageUrl;

    /** 브라우저와 앱 버전. 둘 다 없으면 DB에서 읽을 때 null */
    @Embedded
    private ClientInfo clientInfo;

    private Boolean helpful;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "notified_at")
    private Instant notifiedAt;

    /**
     * 화면이 보낸 값을 각 값의 규칙대로 정리해 의견을 만든다. 외부에서는 {@link #submit}으로만 만든다.
     * 값 하나에 대한 규칙(길이, 형식)은 여기서 각 값이 검사하고, 값 사이의 규칙은 {@link #submit}이 검사한다.
     *
     * @param content   화면이 보낸 의견 내용
     * @param createdAt 받은 시각
     * @throws IllegalArgumentException 값 하나의 규칙을 어긴 경우
     */
    private Feedback(FeedbackContent content, Instant createdAt) {
        this.type = content.type();
        this.message = FeedbackMessage.from(content.message()).orElse(null);
        this.contactEmail = ContactEmail.from(content.contactEmail()).orElse(null);
        this.pageUrl = PageUrl.from(content.pageUrl());
        this.clientInfo = ClientInfo.of(content.userAgent(), content.appVersion());
        this.helpful = content.helpful();
        this.createdAt = createdAt;
    }

    /**
     * 사용자가 보낸 의견을 받는다. 앞뒤 공백을 지우고 빈 값은 없는 값으로 본다.
     * 규칙:
     * <ul>
     *   <li>PAGE가 아닌 의견은 내용이 있어야 한다.</li>
     *   <li>Yes/No 답(helpful)은 PAGE 의견에만 있을 수 있고, PAGE 의견에는 반드시 있어야 한다.</li>
     * </ul>
     * 값 하나의 규칙(필수 여부, 길이, 형식)은 {@link FeedbackMessage}, {@link ContactEmail}, {@link PageUrl},
     * {@link ClientInfo}가 지킨다.
     *
     * @param content    화면이 보낸 의견 내용
     * @param receivedAt 받은 시각
     * @return 저장할 의견
     * @throws IllegalArgumentException 위 규칙을 어긴 경우
     */
    public static Feedback submit(FeedbackContent content, Instant receivedAt) {
        FeedbackType type = content.type();
        if (type == null) {
            throw new IllegalArgumentException("Feedback type is required");
        }
        Feedback feedback = new Feedback(content, receivedAt);
        if (type.requiresMessage() && feedback.message == null) {
            throw new IllegalArgumentException("Please write a message");
        }
        validateHelpful(type, feedback.helpful);
        return feedback;
    }

    /**
     * 운영자에게 알렸다고 표시한다. 이미 알린 의견이면 처음 알린 시각을 유지한다.
     *
     * @param at 알린 시각
     */
    public void markNotified(Instant at) {
        if (notifiedAt == null) {
            notifiedAt = at;
        }
    }

    /**
     * 운영자에게 보낼 알림 메일을 만든다. 이미 알린 의견이면 보낼 메일이 없다.
     * 제목은 "접두어 (종류 #번호)"로 만들고 사용자가 쓴 값을 넣지 않는다. 사용자가 쓴 값은 본문에만 넣는다.
     * 접두어의 줄바꿈은 공백으로 바꾸고, 비었으면 기본 접두어를 쓴다.
     *
     * @param subjectPrefix 제목 앞부분(운영과 시험 발송을 구분하는 설정값). 없으면 기본값
     * @return 보낼 메일. 이미 알린 의견이면 빈 값
     * @throws IllegalStateException 아직 저장하지 않아 번호가 없는 경우
     */
    public Optional<FeedbackMail> pendingMail(String subjectPrefix) {
        if (id == null) {
            throw new IllegalStateException("Feedback must be saved before notifying");
        }
        if (isNotified()) {
            return Optional.empty();
        }
        String subject = singleLinePrefix(subjectPrefix) + " (" + type + " #" + id + ")";
        return Optional.of(new FeedbackMail(subject, mailBody()));
    }

    /**
     * 알림 메일 본문을 만든다.
     *
     * @return 일반 텍스트 본문
     */
    private String mailBody() {
        StringBuilder body = new StringBuilder()
                .append("종류: ").append(type).append('\n')
                .append("번호: ").append(id).append('\n')
                .append("받은 시각: ").append(createdAt).append('\n')
                .append("페이지: ").append(pageUrl.value()).append('\n')
                .append("연락처: ").append(orNone(contactEmailText())).append('\n');
        if (helpful != null) {
            body.append("도움이 됐나요: ").append(helpful ? "예" : "아니오").append('\n');
        }
        body.append("앱 버전: ").append(orNone(appVersionText())).append('\n')
                .append("브라우저: ").append(orNone(userAgentText())).append("\n\n")
                .append("내용:\n").append(orNone(messageText())).append('\n');
        return body.toString();
    }

    /**
     * 제목 접두어를 한 줄로 만든다.
     *
     * @param prefix 설정한 접두어. 없으면 null
     * @return 줄바꿈을 공백으로 바꾼 접두어, 비었으면 기본 접두어
     */
    private static String singleLinePrefix(String prefix) {
        String value = blankToNull(prefix == null ? null : prefix.replaceAll("[\\r\\n]+", " "));
        if (value == null) {
            return DEFAULT_SUBJECT_PREFIX;
        }
        return value;
    }

    /**
     * 내용 문자열을 돌려준다.
     *
     * @return 내용, 없으면 null
     */
    private String messageText() {
        if (message == null) {
            return null;
        }
        return message.value();
    }

    /**
     * 답장 이메일 문자열을 돌려준다.
     *
     * @return 이메일, 적지 않았으면 null
     */
    private String contactEmailText() {
        if (contactEmail == null) {
            return null;
        }
        return contactEmail.value();
    }

    /**
     * 앱 버전 문자열을 돌려준다.
     *
     * @return 앱 버전, 없으면 null
     */
    private String appVersionText() {
        if (clientInfo == null) {
            return null;
        }
        return clientInfo.appVersion();
    }

    /**
     * 브라우저 정보 문자열을 돌려준다.
     *
     * @return 브라우저 정보, 없으면 null
     */
    private String userAgentText() {
        if (clientInfo == null) {
            return null;
        }
        return clientInfo.userAgent();
    }

    /**
     * 값이 없으면 본문에 "(없음)"을 쓴다.
     *
     * @param value 본문에 넣을 값. 없으면 null
     * @return 값 또는 "(없음)"
     */
    private static String orNone(String value) {
        if (value == null) {
            return "(없음)";
        }
        return value;
    }

    /**
     * 운영자에게 아직 알리지 않았는지 알려 준다.
     *
     * @return 알리지 않았으면 true
     */
    public boolean isNotified() {
        return notifiedAt != null;
    }

    /**
     * Yes/No 답이 의견 종류와 맞는지 확인한다.
     *
     * @param type    의견 종류
     * @param helpful Yes면 true, No면 false, 답이 없으면 null
     * @throws IllegalArgumentException PAGE 의견에 답이 없거나, PAGE가 아닌 의견에 답이 있는 경우
     */
    private static void validateHelpful(FeedbackType type, Boolean helpful) {
        if (type == FeedbackType.PAGE && helpful == null) {
            throw new IllegalArgumentException("Page feedback needs a yes or no answer");
        }
        if (type != FeedbackType.PAGE && helpful != null) {
            throw new IllegalArgumentException("Only page feedback can have a yes or no answer");
        }
    }

    /**
     * 앞뒤 공백을 지우고, 비었으면 null로 바꾼다.
     *
     * @param value 정리할 값
     * @return 정리한 값, 또는 null
     */
    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.strip();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed;
    }
}
