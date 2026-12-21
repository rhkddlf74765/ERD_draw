package com.example.ERD_generator.feedback.domain;

import jakarta.persistence.AttributeConverter;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 의견에 답장받을 이메일. 적지 않은 상태도 이 객체가 표현하므로 의견은 null을 다루지 않는다.
 * 형식과 길이를 스스로 검사한다. 답장 주소로만 쓰므로 실제로 받을 수 있는 주소인지는 확인하지 않는다.
 */
public final class ContactEmail {

    /** 이메일 주소의 최대 길이(RFC 5321) */
    static final int MAX_LENGTH = 254;

    /** 형식만 대강 본다 */
    private static final Pattern FORMAT = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    /** 이메일을 적지 않은 상태 */
    private static final ContactEmail NONE = new ContactEmail(null);

    /** 공백을 정리한 주소. 적지 않았으면 null이며 이 클래스 밖으로 null을 내보내지 않는다 */
    private final String value;

    /**
     * 검사를 마친 주소로 만든다. 외부에서는 {@link #from}으로만 만든다.
     *
     * @param value 공백을 정리한 주소. 적지 않은 상태면 null
     */
    private ContactEmail(String value) {
        this.value = value;
    }

    /**
     * 사용자가 적은 이메일을 받는다. 앞뒤 공백을 지우고, 공백뿐이면 적지 않은 상태로 본다.
     *
     * @param raw 화면이 보낸 이메일. 없으면 null
     * @return 이메일, 또는 적지 않은 상태
     * @throws IllegalArgumentException 형식이 맞지 않거나 너무 긴 경우
     */
    public static ContactEmail from(String raw) {
        if (raw == null || raw.isBlank()) {
            return NONE;
        }
        String value = raw.strip();
        if (value.length() > MAX_LENGTH || !FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("Please enter a valid email address");
        }
        return new ContactEmail(value);
    }

    /**
     * 주소를 돌려주고, 적지 않았으면 대신 쓸 값을 돌려준다.
     *
     * @param fallback 적지 않았을 때 쓸 값
     * @return 주소 또는 대신 쓸 값
     */
    public String valueOr(String fallback) {
        if (value == null) {
            return fallback;
        }
        return value;
    }

    /**
     * 같은 주소(또는 둘 다 적지 않은 상태)면 같다고 본다.
     *
     * @param other 비교할 객체
     * @return 같은 주소면 true
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ContactEmail that)) {
            return false;
        }
        return Objects.equals(value, that.value);
    }

    /**
     * 주소로 해시를 만든다.
     *
     * @return 해시 값
     */
    @Override
    public int hashCode() {
        return Objects.hashCode(value);
    }

    /**
     * DB 컬럼과 이메일을 바꾼다. 적지 않은 상태는 NULL로 저장하고, NULL은 적지 않은 상태로 읽는다.
     * DB의 값은 저장할 때 이미 검사를 거쳤으므로 읽을 때 다시 검사하지 않는다.
     * 규칙이 바뀌어도 예전에 받은 의견을 읽을 수 있어야 하기 때문이다.
     */
    public static class JpaConverter implements AttributeConverter<ContactEmail, String> {

        /**
         * 이메일을 컬럼 값으로 바꾼다.
         *
         * @param email 이메일
         * @return 주소, 적지 않았으면 null
         */
        @Override
        public String convertToDatabaseColumn(ContactEmail email) {
            if (email == null) {
                return null;
            }
            return email.value;
        }

        /**
         * 컬럼 값을 이메일로 바꾼다.
         *
         * @param column 저장된 주소. 없으면 null
         * @return 이메일, 또는 적지 않은 상태
         */
        @Override
        public ContactEmail convertToEntityAttribute(String column) {
            if (column == null) {
                return NONE;
            }
            return new ContactEmail(column);
        }
    }
}
