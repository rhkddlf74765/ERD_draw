package com.example.ERD_generator.feedback.domain;

/**
 * 의견을 보낸 화면(또는 의견 대상 문서)의 주소. 모든 의견에 반드시 있고, 길이를 스스로 검사한다.
 */
public final class PageUrl {

    /** 브라우저가 다루는 주소 길이를 넉넉히 받는 상한 */
    static final int MAX_LENGTH = 2048;

    /** 공백을 정리한 주소 */
    private final String value;

    /**
     * 검사를 마친 주소로 만든다. 외부에서는 {@link #from}으로만 만든다.
     *
     * @param value 공백을 정리한 주소
     */
    private PageUrl(String value) {
        this.value = value;
    }

    /**
     * 화면이 보낸 주소를 받는다. 앞뒤 공백을 지운다.
     * 상한을 넘으면 자르지 않고 거부한다. 잘린 주소로는 어느 화면인지 알 수 없기 때문이다.
     *
     * @param raw 화면이 보낸 주소
     * @return 주소
     * @throws IllegalArgumentException 주소가 없거나 공백뿐이거나 상한을 넘는 경우
     */
    public static PageUrl from(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Page URL is required");
        }
        String value = raw.strip();
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("Page URL must be at most " + MAX_LENGTH + " characters");
        }
        return new PageUrl(value);
    }

    /**
     * 저장된 주소를 검사 없이 되살린다. {@link Feedback#restore}만 부른다.
     * 저장할 때 이미 검사를 거쳤고, 규칙이 바뀌어도 예전 값을 읽을 수 있어야 하기 때문이다.
     *
     * @param stored 저장된 주소
     * @return 주소
     */
    static PageUrl restore(String stored) {
        return new PageUrl(stored);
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
