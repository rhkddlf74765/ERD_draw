package com.example.ERD_generator.feedback.domain;

import jakarta.persistence.AttributeConverter;
import java.util.Objects;

/**
 * 사용자가 쓴 의견 내용. 내용이 없는 상태도 이 객체가 표현하므로 의견은 null을 다루지 않는다.
 * 길이 상한과 공백 처리를 스스로 지킨다. 내용이 반드시 있어야 하는지는 의견 종류에 따라 다르므로
 * {@link Feedback}이 {@link #isEmpty}로 묻는다.
 */
public final class FeedbackMessage {

    /** 화면 입력 제한과 같은 상한 */
    static final int MAX_LENGTH = 5000;

    /** 내용이 없는 상태 */
    private static final FeedbackMessage NONE = new FeedbackMessage(null);

    /** 공백을 정리한 내용. 없으면 null이며 이 클래스 밖으로 null을 내보내지 않는다 */
    private final String value;

    /**
     * 검사를 마친 내용으로 만든다. 외부에서는 {@link #from}으로만 만든다.
     *
     * @param value 공백을 정리한 내용. 없는 상태면 null
     */
    private FeedbackMessage(String value) {
        this.value = value;
    }

    /**
     * 사용자가 쓴 내용을 받는다. 앞뒤 공백을 지우고, 공백뿐이면 내용이 없는 상태로 본다.
     * 상한을 넘으면 자르지 않고 거부한다. 잘라서 받으면 사용자가 모르는 사이 내용이 사라지기 때문이다.
     *
     * @param raw 화면이 보낸 내용. 없으면 null
     * @return 내용, 또는 내용이 없는 상태
     * @throws IllegalArgumentException 상한을 넘는 경우
     */
    public static FeedbackMessage from(String raw) {
        if (raw == null || raw.isBlank()) {
            return NONE;
        }
        String value = raw.strip();
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("Message must be at most " + MAX_LENGTH + " characters");
        }
        return new FeedbackMessage(value);
    }

    /**
     * 내용이 없는지 알려 준다.
     *
     * @return 내용이 없으면 true
     */
    public boolean isEmpty() {
        return value == null;
    }

    /**
     * 내용을 돌려주고, 없으면 대신 쓸 값을 돌려준다.
     *
     * @param fallback 내용이 없을 때 쓸 값
     * @return 내용 또는 대신 쓸 값
     */
    public String valueOr(String fallback) {
        if (value == null) {
            return fallback;
        }
        return value;
    }

    /**
     * 같은 내용(또는 둘 다 없는 상태)이면 같다고 본다.
     *
     * @param other 비교할 객체
     * @return 같은 내용이면 true
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof FeedbackMessage that)) {
            return false;
        }
        return Objects.equals(value, that.value);
    }

    /**
     * 내용으로 해시를 만든다.
     *
     * @return 해시 값
     */
    @Override
    public int hashCode() {
        return Objects.hashCode(value);
    }

    /**
     * DB 컬럼과 내용을 바꾼다. 없는 상태는 NULL로 저장하고, NULL은 없는 상태로 읽는다.
     * DB의 값은 저장할 때 이미 검사를 거쳤으므로 읽을 때 다시 검사하지 않는다.
     */
    public static class JpaConverter implements AttributeConverter<FeedbackMessage, String> {

        /**
         * 내용을 컬럼 값으로 바꾼다.
         *
         * @param message 내용
         * @return 내용 문자열, 없으면 null
         */
        @Override
        public String convertToDatabaseColumn(FeedbackMessage message) {
            if (message == null) {
                return null;
            }
            return message.value;
        }

        /**
         * 컬럼 값을 내용으로 바꾼다.
         *
         * @param column 저장된 내용. 없으면 null
         * @return 내용, 또는 내용이 없는 상태
         */
        @Override
        public FeedbackMessage convertToEntityAttribute(String column) {
            if (column == null) {
                return NONE;
            }
            return new FeedbackMessage(column);
        }
    }
}
