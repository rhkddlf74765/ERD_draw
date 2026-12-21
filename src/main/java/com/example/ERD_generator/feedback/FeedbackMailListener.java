package com.example.ERD_generator.feedback;

import com.example.ERD_generator.feedback.application.port.out.FeedbackStore;
import com.example.ERD_generator.feedback.domain.Feedback;
import com.example.ERD_generator.feedback.domain.FeedbackMail;
import java.time.Instant;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 의견이 저장되면 운영자에게 알림 메일을 보낸다. {@code app.feedback.mail.enabled=true}일 때만 등록된다.
 * 저장이 커밋된 뒤 다른 스레드에서 보내므로, 메일 서버가 느려도 의견 보내기 응답은 기다리지 않는다.
 * 보내지 못한 메일(앱 재시작, 발송 실패, 시간당 상한 초과)은 다시 보내지 않는다. 의견은 DB에 남고 알린 시각만 비어 있다(2026-12-18 결정).
 * 메일 제목·본문과 보낼지 여부는 {@link Feedback#pendingMail}이 정하고, 이 클래스는 순서만 조율한다.
 * 메일을 보내는 동안에는 트랜잭션을 열지 않는다. SMTP가 느리면 그동안 DB 연결을 붙잡아 다른 요청이 연결을 기다리게 되기 때문이다.
 */
@Slf4j
@Component
@EnableAsync
@ConditionalOnProperty(name = "app.feedback.mail.enabled", havingValue = "true")
public class FeedbackMailListener {

    private final FeedbackStore feedbackStore;
    private final FeedbackService feedbackService;
    private final FeedbackRateLimiter rateLimiter;
    private final JavaMailSender mailSender;
    private final String to;
    private final String from;
    private final String subjectPrefix;

    /**
     * 받는 주소와 보내는 주소, 제목 접두어로 리스너를 만든다.
     *
     * @param feedbackStore      의견 저장소
     * @param feedbackService    알린 시각을 기록하는 서비스
     * @param rateLimiter        시간당 메일 수 제한
     * @param mailSender         SMTP 발송기
     * @param to                 운영자 메일 주소
     * @param from               보내는 계정 주소(SMTP 계정과 같아야 한다)
     * @param subjectPrefix      제목 앞부분
     * @throws IllegalStateException 메일을 켰는데 받는 주소나 보내는 주소가 없는 경우. 기동할 때 알 수 있게 한다
     */
    public FeedbackMailListener(
            FeedbackStore feedbackStore,
            FeedbackService feedbackService,
            FeedbackRateLimiter rateLimiter,
            JavaMailSender mailSender,
            @Value("${app.feedback.mail.to:}") String to,
            @Value("${app.feedback.mail.from:}") String from,
            @Value("${app.feedback.mail.subject-prefix:}") String subjectPrefix
    ) {
        if (to.isBlank() || from.isBlank()) {
            throw new IllegalStateException("Feedback mail is enabled but FEEDBACK_MAIL_TO or MAIL_USERNAME is empty");
        }
        this.feedbackStore = feedbackStore;
        this.feedbackService = feedbackService;
        this.rateLimiter = rateLimiter;
        this.mailSender = mailSender;
        this.to = to.strip();
        this.from = from.strip();
        this.subjectPrefix = subjectPrefix;
    }

    /**
     * 저장된 의견의 알림 메일을 보내고 알린 시각을 기록한다.
     * 이미 알렸거나 시간당 상한을 넘었으면 보내지 않는다. 발송에 실패하면 로그만 남기고 알린 시각을 비워 둔다.
     * 로그에는 의견 번호와 실패 종류만 남기고 사용자가 쓴 값은 남기지 않는다.
     *
     * @param event 저장한 의견의 번호
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSubmitted(FeedbackSubmitted event) {
        Optional<Feedback> found = feedbackStore.findById(event.feedbackId());
        if (found.isEmpty()) {
            return;
        }
        Feedback feedback = found.get();
        Optional<FeedbackMail> mail = feedback.pendingMail(subjectPrefix);
        if (mail.isEmpty()) {
            return;
        }
        if (!rateLimiter.tryAcquireMail()) {
            log.warn("FeedbackMailSkipped id={} reason=hourly-limit", feedback.getId());
            return;
        }
        try {
            mailSender.send(toMessage(mail.get()));
        } catch (MailException exception) {
            log.warn("FeedbackMailFailed id={} error={}", feedback.getId(), exception.getClass().getSimpleName());
            return;
        }
        feedbackService.markNotified(feedback.getId(), Instant.now());
    }

    /**
     * 알림 메일을 SMTP 메시지로 옮긴다.
     *
     * @param mail 제목과 본문
     * @return 보낼 메시지
     */
    private SimpleMailMessage toMessage(FeedbackMail mail) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(mail.subject());
        message.setText(mail.body());
        return message;
    }
}
