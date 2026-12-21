package com.example.ERD_generator.feedback;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * 사용자가 쓴 의견 내용. 길이 상한과 공백 처리를 스스로 지킨다.
 * 내용이 반드시 있어야 하는지는 의견 종류에 따라 다르므로 {@link Feedback}이 정한다.
 */
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FeedbackMessage {

    /** 화면 입력 제한과 같은 상한 */
    static final int MAX_LENGTH = 5000;

    @Column(name = "message", length = MAX_LENGTH)
    private String value;

    /**
     * 검사를 마친 내용으로 만든다. 외부에서는 {@link #from}으로만 만든다.
     *
     * @param value 공백을 정리한 내용
     */
    private FeedbackMessage(String value) {
        this.value = value;
    }

    /**
     * 사용자가 쓴 내용을 받는다. 앞뒤 공백을 지우고, 공백뿐이면 내용이 없는 것으로 본다.
     * 상한을 넘으면 자르지 않고 거부한다. 잘라서 받으면 사용자가 모르는 사이 내용이 사라지기 때문이다.
     *
     * @param raw 화면이 보낸 내용. 없으면 null
     * @return 내용. 없거나 공백뿐이면 빈 값
     * @throws IllegalArgumentException 상한을 넘는 경우
     */
    public static Optional<FeedbackMessage> from(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String value = raw.strip();
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("Message must be at most " + MAX_LENGTH + " characters");
        }
        return Optional.of(new FeedbackMessage(value));
    }

    /**
     * 내용 문자열을 돌려준다.
     *
     * @return 공백을 정리한 내용
     */
    public String value() {
        return value;
    }
}
