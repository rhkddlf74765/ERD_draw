package com.example.ERD_generator.feedback;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.Optional;
import java.util.regex.Pattern;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * 의견에 답장받을 이메일. 사용자가 적은 경우에만 있고, 형식과 길이를 스스로 검사한다.
 * 답장 주소로만 쓰므로 실제로 받을 수 있는 주소인지는 확인하지 않는다.
 */
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ContactEmail {

    /** 이메일 주소의 최대 길이(RFC 5321) */
    static final int MAX_LENGTH = 254;

    /** 형식만 대강 본다 */
    private static final Pattern FORMAT = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    @Column(name = "contact_email", length = MAX_LENGTH)
    private String value;

    /**
     * 검사를 마친 주소로 만든다. 외부에서는 {@link #from}으로만 만든다.
     *
     * @param value 공백을 정리한 주소
     */
    private ContactEmail(String value) {
        this.value = value;
    }

    /**
     * 사용자가 적은 이메일을 받는다. 앞뒤 공백을 지우고, 공백뿐이면 적지 않은 것으로 본다.
     *
     * @param raw 화면이 보낸 이메일. 없으면 null
     * @return 이메일. 적지 않았으면 빈 값
     * @throws IllegalArgumentException 형식이 맞지 않거나 너무 긴 경우
     */
    public static Optional<ContactEmail> from(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String value = raw.strip();
        if (value.length() > MAX_LENGTH || !FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("Please enter a valid email address");
        }
        return Optional.of(new ContactEmail(value));
    }

    /**
     * 주소 문자열을 돌려준다.
     *
     * @return 공백을 정리한 주소
     */
    public String value() {
        return value;
    }
}
