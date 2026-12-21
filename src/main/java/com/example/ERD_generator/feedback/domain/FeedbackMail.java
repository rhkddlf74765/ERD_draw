package com.example.ERD_generator.feedback.domain;

/**
 * 운영자에게 보낼 의견 알림 메일의 제목과 본문. {@link Feedback#pendingMail}이 {@link #compose}로 만든다.
 * 메일 헤더(제목)에는 사용자가 쓴 값을 넣지 않는다. 줄바꿈이 섞인 값이 헤더에 들어가면 다른 헤더를 끼워 넣을 수 있기 때문이다.
 * 제목은 "접두어 (종류 #번호)"이고, 접두어는 운영과 시험 발송을 구분하는 설정값이다.
 *
 * @param subject 제목. 줄바꿈이 없다
 * @param body    본문(일반 텍스트)
 */
public record FeedbackMail(String subject, String body) {

    /** 접두어를 설정하지 않았을 때 쓰는 제목 앞부분 */
    static final String DEFAULT_SUBJECT_PREFIX = "[erd-draw] feedback";

    /**
     * 제목에 줄바꿈이 없는지 확인한다.
     *
     * @param subject 제목
     * @param body    본문
     * @throws IllegalArgumentException 제목이나 본문이 없거나, 제목에 줄바꿈이 있는 경우
     */
    public FeedbackMail {
        if (subject == null || subject.isBlank() || body == null) {
            throw new IllegalArgumentException("Mail subject and body are required");
        }
        if (subject.indexOf('\r') >= 0 || subject.indexOf('\n') >= 0) {
            throw new IllegalArgumentException("Mail subject must be a single line");
        }
    }

    /**
     * 접두어와 의견 표시로 제목을 만들어 메일을 만든다.
     * 접두어의 줄바꿈은 공백으로 바꿔 제목을 한 줄로 유지하고, 접두어가 없거나 비었으면 기본 접두어를 쓴다.
     *
     * @param subjectPrefix 설정한 제목 앞부분. 없으면 null
     * @param reference     어떤 의견인지 나타내는 표시(종류와 번호). 사용자가 쓴 값을 넣지 않는다
     * @param body          본문
     * @return 보낼 메일
     * @throws IllegalArgumentException 본문이 없거나, 표시에 줄바꿈이 있어 제목이 한 줄이 아닌 경우
     */
    static FeedbackMail compose(String subjectPrefix, String reference, String body) {
        return new FeedbackMail(singleLinePrefix(subjectPrefix) + " (" + reference + ")", body);
    }

    /**
     * 제목 접두어를 한 줄로 만든다.
     *
     * @param prefix 설정한 접두어. 없으면 null
     * @return 줄바꿈을 공백으로 바꾸고 앞뒤 공백을 지운 접두어. 비었으면 기본 접두어
     */
    private static String singleLinePrefix(String prefix) {
        if (prefix == null) {
            return DEFAULT_SUBJECT_PREFIX;
        }
        String value = prefix.replaceAll("[\\r\\n]+", " ").strip();
        if (value.isEmpty()) {
            return DEFAULT_SUBJECT_PREFIX;
        }
        return value;
    }
}
