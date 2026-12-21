package com.example.ERD_generator.feedback.application.port.out;

/**
 * 알림 메일을 보내지 못했을 때 메일 어댑터가 던진다. 발송 방식의 예외(SMTP 등)를 애플리케이션 계층에 드러내지 않기 위해 감싼다.
 */
public class FeedbackMailSendException extends RuntimeException {

    /**
     * 발송 방식의 예외를 감싸 만든다.
     *
     * @param cause 발송 방식이 던진 예외
     */
    public FeedbackMailSendException(Throwable cause) {
        super("Feedback mail could not be sent", cause);
    }

    /**
     * 로그에 남길 실패 종류를 돌려준다. 메시지에는 주소 같은 값이 섞일 수 있어 예외 클래스 이름만 쓴다.
     *
     * @return 원인 예외의 클래스 이름
     */
    public String reason() {
        return getCause().getClass().getSimpleName();
    }
}
