package com.example.ERD_generator.feedback.domain;

import java.time.Instant;
import java.util.Optional;
import lombok.Getter;

/**
 * 사용자가 보낸 의견 하나. 다른 Aggregate와 잇지 않는 단독 Aggregate Root다.
 * 로그인하지 않아도 보낼 수 있어 사용자와 잇지 않고, 답장이 필요하면 사용자가 직접 적은 이메일만 남는다.
 * 생성 뒤에는 운영자에게 알렸다는 표시({@link #markNotified})만 바뀐다.
 * 저장 방식을 모른다. 저장소는 {@link #snapshot}으로 상태를 꺼내고 {@link #restore}로 되살린다.
 */
@Getter
public class Feedback {

    static final String DEFAULT_SUBJECT_PREFIX = "[erd-draw] feedback";
    /** 메일 본문에서 값이 없는 항목에 쓰는 표시 */
    private static final String NONE_TEXT = "(없음)";

    /** 저장소가 정하는 번호. 저장 전에는 null */
    private final Long id;
    private final FeedbackType type;
    /** 내용. PAGE 의견만 내용이 없을 수 있다 */
    private final FeedbackMessage message;
    /** 답장받을 이메일 */
    private final ContactEmail contactEmail;
    /** 의견을 보낸 화면 주소 */
    private final PageUrl pageUrl;
    /** 브라우저와 앱 버전 */
    private final ClientInfo clientInfo;
    /** 문서 페이지 의견의 Yes/No 답. PAGE가 아니면 null */
    private final Boolean helpful;
    private final Instant createdAt;
    /** 운영자에게 알린 시각. 알리지 않았으면 null */
    private Instant notifiedAt;

    /**
     * 화면이 보낸 값을 각 값의 규칙대로 정리해 새 의견을 만든다. 외부에서는 {@link #submit}으로만 만든다.
     * 값 하나에 대한 규칙(길이, 형식)은 여기서 각 값이 검사하고, 값 사이의 규칙은 {@link #submit}이 검사한다.
     *
     * @param content   화면이 보낸 의견 내용
     * @param createdAt 받은 시각
     * @throws IllegalArgumentException 값 하나의 규칙을 어긴 경우
     */
    private Feedback(FeedbackContent content, Instant createdAt) {
        this.id = null;
        this.type = content.type();
        this.message = FeedbackMessage.from(content.message());
        this.contactEmail = ContactEmail.from(content.contactEmail());
        this.pageUrl = PageUrl.from(content.pageUrl());
        this.clientInfo = ClientInfo.of(content.userAgent(), content.appVersion());
        this.helpful = content.helpful();
        this.createdAt = createdAt;
        this.notifiedAt = null;
    }

    /**
     * 저장된 상태로 의견을 되살린다. 외부에서는 {@link #restore}로만 만든다.
     * 저장할 때 이미 규칙을 거쳤으므로 다시 검사하지 않는다. 규칙이 바뀌어도 예전 의견을 읽을 수 있어야 하기 때문이다.
     *
     * @param snapshot 저장된 상태
     */
    private Feedback(FeedbackSnapshot snapshot) {
        this.id = snapshot.id();
        this.type = snapshot.type();
        this.message = FeedbackMessage.restore(snapshot.message());
        this.contactEmail = ContactEmail.restore(snapshot.contactEmail());
        this.pageUrl = PageUrl.restore(snapshot.pageUrl());
        this.clientInfo = ClientInfo.restore(snapshot.userAgent(), snapshot.appVersion());
        this.helpful = snapshot.helpful();
        this.createdAt = snapshot.createdAt();
        this.notifiedAt = snapshot.notifiedAt();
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
        if (type.requiresMessage() && feedback.message.isEmpty()) {
            throw new IllegalArgumentException("Please write a message");
        }
        validateHelpful(type, feedback.helpful);
        return feedback;
    }

    /**
     * 저장소가 읽은 상태로 의견을 되살린다. 저장소 어댑터가 쓰는 유일한 입구다.
     *
     * @param snapshot 저장된 상태
     * @return 되살린 의견
     */
    public static Feedback restore(FeedbackSnapshot snapshot) {
        return new Feedback(snapshot);
    }

    /**
     * 저장할 상태를 꺼낸다. 값이 없는 항목은 null로 담는다. 저장소 어댑터가 쓰는 유일한 출구다.
     *
     * @return 지금 상태
     */
    public FeedbackSnapshot snapshot() {
        return new FeedbackSnapshot(
                id,
                type,
                message.valueOr(null),
                contactEmail.valueOr(null),
                pageUrl.value(),
                clientInfo.userAgentOr(null),
                clientInfo.appVersionOr(null),
                helpful,
                createdAt,
                notifiedAt
        );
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
                .append("연락처: ").append(contactEmail.valueOr(NONE_TEXT)).append('\n');
        if (helpful != null) {
            body.append("도움이 됐나요: ").append(helpful ? "예" : "아니오").append('\n');
        }
        body.append("앱 버전: ").append(clientInfo.appVersionOr(NONE_TEXT)).append('\n')
                .append("브라우저: ").append(clientInfo.userAgentOr(NONE_TEXT)).append("\n\n")
                .append("내용:\n").append(message.valueOr(NONE_TEXT)).append('\n');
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
