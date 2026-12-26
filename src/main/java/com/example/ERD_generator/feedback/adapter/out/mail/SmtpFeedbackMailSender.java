package com.example.ERD_generator.feedback.adapter.out.mail;

import com.example.ERD_generator.feedback.application.port.out.FeedbackMailSendException;
import com.example.ERD_generator.feedback.application.port.out.FeedbackMailSender;
import com.example.ERD_generator.feedback.domain.FeedbackMail;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * 알림 메일을 SMTP로 운영자에게 보낸다. {@code app.feedback.mail.enabled=true}일 때만 등록된다.
 */
@Component
@ConditionalOnProperty(name = "app.feedback.mail.enabled", havingValue = "true")
class SmtpFeedbackMailSender implements FeedbackMailSender {

    private final JavaMailSender mailSender;
    private final String to;
    private final String from;

    /**
     * 받는 주소와 보내는 주소로 어댑터를 만든다.
     *
     * @param mailSender SMTP 발송기
     * @param to         운영자 메일 주소
     * @param from       보내는 계정 주소(SMTP 계정과 같아야 한다)
     * @throws IllegalStateException 메일을 켰는데 받는 주소나 보내는 주소가 없는 경우. 기동할 때 알 수 있게 한다
     */
    SmtpFeedbackMailSender(
            JavaMailSender mailSender,
            @Value("${app.feedback.mail.to:}") String to,
            @Value("${app.feedback.mail.from:}") String from
    ) {
        if (to.isBlank() || from.isBlank()) {
            throw new IllegalStateException("Feedback mail is enabled but FEEDBACK_MAIL_TO or MAIL_USERNAME is empty");
        }
        this.mailSender = mailSender;
        this.to = to.strip();
        this.from = from.strip();
    }

    /**
     * 메일을 SMTP 메시지로 옮겨 보낸다.
     *
     * @param mail 제목과 본문
     * @throws FeedbackMailSendException SMTP 서버가 거부했거나 연결하지 못한 경우
     */
    @Override
    public void send(FeedbackMail mail) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(mail.subject());
        message.setText(mail.body());
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            throw new FeedbackMailSendException(exception);
        }
    }
}
