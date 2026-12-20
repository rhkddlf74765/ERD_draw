package com.example.ERD_generator.feedback;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Optional;
import java.util.regex.Pattern;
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

    static final int MAX_MESSAGE_LENGTH = 5000;
    static final int MAX_EMAIL_LENGTH = 254;
    static final int MAX_PAGE_URL_LENGTH = 2048;
    static final int MAX_USER_AGENT_LENGTH = 512;
    static final int MAX_APP_VERSION_LENGTH = 50;
    static final int MAX_DSL_LENGTH = 100_000;
    /** 메일에 넣는 DSL의 최대 글자 수. 전체는 DB에 있다 */
    static final int MAX_MAIL_DSL_LENGTH = 20_000;
    static final String DEFAULT_SUBJECT_PREFIX = "[erd-draw] feedback";

    /** 형식만 대강 본다. 답장 주소로만 쓰므로 실제 존재 여부는 확인하지 않는다 */
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FeedbackType type;

    @Column(length = MAX_MESSAGE_LENGTH)
    private String message;

    @Column(name = "contact_email", length = MAX_EMAIL_LENGTH)
    private String contactEmail;

    @Column(name = "page_url", nullable = false, length = MAX_PAGE_URL_LENGTH)
    private String pageUrl;

    @Column(name = "user_agent", length = MAX_USER_AGENT_LENGTH)
    private String userAgent;

    @Column(name = "app_version", length = MAX_APP_VERSION_LENGTH)
    private String appVersion;

    @Column(columnDefinition = "TEXT")
    private String dsl;

    private Boolean helpful;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "notified_at")
    private Instant notifiedAt;

    /**
     * 검증을 마친 값으로 의견을 만든다. 외부에서는 {@link #submit}으로만 만든다.
     *
     * @param content   검증을 마친 의견 내용
     * @param createdAt 받은 시각
     */
    private Feedback(FeedbackContent content, Instant createdAt) {
        this.type = content.type();
        this.message = content.message();
        this.contactEmail = content.contactEmail();
        this.pageUrl = content.pageUrl();
        this.userAgent = content.userAgent();
        this.appVersion = content.appVersion();
        this.dsl = content.dsl();
        this.helpful = content.helpful();
        this.createdAt = createdAt;
    }

    /**
     * 사용자가 보낸 의견을 받는다. 앞뒤 공백을 지우고 빈 값은 없는 값으로 본다.
     * 규칙:
     * <ul>
     *   <li>PAGE가 아닌 의견은 내용이 있어야 한다.</li>
     *   <li>Yes/No 답(helpful)은 PAGE 의견에만 있을 수 있고, PAGE 의견에는 반드시 있어야 한다.</li>
     *   <li>이메일은 적었다면 형식이 맞아야 한다.</li>
     *   <li>의견을 보낸 화면 주소(pageUrl)는 반드시 있어야 한다.</li>
     *   <li>사용자가 쓴 값(내용, 이메일, 주소, DSL)이 상한을 넘으면 거부한다. 브라우저 정보(userAgent)는 잘라서 받는다.</li>
     * </ul>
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
        String message = limited(blankToNull(content.message()), MAX_MESSAGE_LENGTH, "Message");
        if (type.requiresMessage() && message == null) {
            throw new IllegalArgumentException("Please write a message");
        }
        validateHelpful(type, content.helpful());

        FeedbackContent normalized = new FeedbackContent(
                type,
                message,
                validEmail(blankToNull(content.contactEmail())),
                requiredPageUrl(content.pageUrl()),
                truncated(blankToNull(content.userAgent()), MAX_USER_AGENT_LENGTH),
                truncated(blankToNull(content.appVersion()), MAX_APP_VERSION_LENGTH),
                limited(blankToNull(content.dsl()), MAX_DSL_LENGTH, "Attached DSL"),
                content.helpful()
        );
        return new Feedback(normalized, receivedAt);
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
     * 알림 메일 본문을 만든다. 첨부 DSL은 메일용 상한까지만 넣는다.
     *
     * @return 일반 텍스트 본문
     */
    private String mailBody() {
        StringBuilder body = new StringBuilder()
                .append("종류: ").append(type).append('\n')
                .append("번호: ").append(id).append('\n')
                .append("받은 시각: ").append(createdAt).append('\n')
                .append("페이지: ").append(pageUrl).append('\n')
                .append("연락처: ").append(orNone(contactEmail)).append('\n');
        if (helpful != null) {
            body.append("도움이 됐나요: ").append(helpful ? "예" : "아니오").append('\n');
        }
        body.append("앱 버전: ").append(orNone(appVersion)).append('\n')
                .append("브라우저: ").append(orNone(userAgent)).append("\n\n")
                .append("내용:\n").append(orNone(message)).append('\n');
        if (dsl != null) {
            body.append("\n첨부 DSL:\n").append(truncated(dsl, MAX_MAIL_DSL_LENGTH));
            if (dsl.length() > MAX_MAIL_DSL_LENGTH) {
                body.append("\n(메일에는 앞 ").append(MAX_MAIL_DSL_LENGTH).append("자만 넣었다. 전체는 DB에 있다)");
            }
            body.append('\n');
        }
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
     * 답장 받을 이메일의 형식과 길이를 확인한다.
     *
     * @param email 공백을 정리한 이메일. 없으면 null
     * @return 그대로의 이메일, 또는 null
     * @throws IllegalArgumentException 형식이 맞지 않거나 너무 긴 경우
     */
    private static String validEmail(String email) {
        if (email == null) {
            return null;
        }
        if (email.length() > MAX_EMAIL_LENGTH || !EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("Please enter a valid email address");
        }
        return email;
    }

    /**
     * 의견을 보낸 화면 주소가 있는지와 길이를 확인한다.
     *
     * @param pageUrl 화면이 보낸 주소
     * @return 공백을 정리한 주소
     * @throws IllegalArgumentException 주소가 없거나 너무 긴 경우
     */
    private static String requiredPageUrl(String pageUrl) {
        String value = blankToNull(pageUrl);
        if (value == null) {
            throw new IllegalArgumentException("Page URL is required");
        }
        return limited(value, MAX_PAGE_URL_LENGTH, "Page URL");
    }

    /**
     * 사용자가 쓴 값이 상한을 넘으면 거부한다. 잘라서 받으면 사용자가 모르는 사이 내용이 사라지기 때문이다.
     *
     * @param value 확인할 값. 없으면 null
     * @param max   최대 글자 수
     * @param label 오류 문구에 쓸 항목 이름
     * @return 그대로의 값, 또는 null
     * @throws IllegalArgumentException 상한을 넘는 경우
     */
    private static String limited(String value, int max, String label) {
        if (value != null && value.length() > max) {
            throw new IllegalArgumentException(label + " must be at most " + max + " characters");
        }
        return value;
    }

    /**
     * 브라우저가 자동으로 채운 값은 상한까지만 남긴다. 사용자가 고칠 수 없는 값이라 거부하지 않는다.
     *
     * @param value 자를 값. 없으면 null
     * @param max   최대 글자 수
     * @return 상한까지 자른 값, 또는 null
     */
    private static String truncated(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max);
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
