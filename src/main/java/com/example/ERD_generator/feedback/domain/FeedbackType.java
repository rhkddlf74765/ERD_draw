package com.example.ERD_generator.feedback.domain;

import java.util.Locale;

/**
 * 의견의 종류. 화면은 소문자(bug, question, idea, docs, page)로 보낸다.
 * PAGE는 문서 페이지의 "Was this page helpful?" 위젯이 보내는 의견이고, 나머지는 /feedback 양식에서 고른다.
 */
public enum FeedbackType {
    BUG,
    QUESTION,
    IDEA,
    DOCS,
    PAGE;

    /**
     * 화면이 보낸 종류 이름을 종류로 바꾼다. 대소문자는 가리지 않는다.
     *
     * @param value 화면이 보낸 종류 이름
     * @return 해당 종류
     * @throws IllegalArgumentException 값이 없거나 알 수 없는 종류인 경우
     */
    public static FeedbackType from(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Feedback type is required");
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Unknown feedback type: " + value);
        }
    }

    /**
     * 이 종류의 의견에 내용(message)이 반드시 있어야 하는지 알려 준다.
     * 문서 페이지 위젯은 Yes/No만 눌러도 보낼 수 있으므로 PAGE만 내용이 없어도 된다.
     *
     * @return 내용이 필요하면 true
     */
    boolean requiresMessage() {
        return this != PAGE;
    }
}
