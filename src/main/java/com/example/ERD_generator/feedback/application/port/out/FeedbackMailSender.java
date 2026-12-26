package com.example.ERD_generator.feedback.application.port.out;

import com.example.ERD_generator.feedback.domain.FeedbackMail;

/**
 * 운영자에게 알림 메일을 보내는 출력 포트. 받는 주소와 보내는 주소, 발송 방식(SMTP 등)은 어댑터가 정한다.
 */
public interface FeedbackMailSender {

    /**
     * 알림 메일 한 통을 보낸다.
     *
     * @param mail 제목과 본문
     * @throws FeedbackMailSendException 보내지 못한 경우
     */
    void send(FeedbackMail mail);
}
