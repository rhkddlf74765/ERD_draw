package com.example.ERD_generator.feedback.domain;

/**
 * 운영자에게 보낼 의견 알림 메일의 제목과 본문. {@link Feedback#pendingMail}만 만든다.
 * 메일 헤더(제목)에는 사용자가 쓴 값을 넣지 않는다. 줄바꿈이 섞인 값이 헤더에 들어가면 다른 헤더를 끼워 넣을 수 있기 때문이다.
 *
 * @param subject 제목. 줄바꿈이 없다
 * @param body    본문(일반 텍스트)
 */
public record FeedbackMail(String subject, String body) {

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
}
