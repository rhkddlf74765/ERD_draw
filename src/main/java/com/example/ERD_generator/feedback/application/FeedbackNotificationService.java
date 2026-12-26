package com.example.ERD_generator.feedback.application;

import com.example.ERD_generator.feedback.application.port.in.NotifyFeedbackUseCase;
import com.example.ERD_generator.feedback.application.port.out.FeedbackMailSendException;
import com.example.ERD_generator.feedback.application.port.out.FeedbackMailSender;
import com.example.ERD_generator.feedback.application.port.out.FeedbackRateLimit;
import com.example.ERD_generator.feedback.application.port.out.FeedbackStore;
import com.example.ERD_generator.feedback.domain.Feedback;
import com.example.ERD_generator.feedback.domain.FeedbackMail;
import java.time.Instant;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 저장된 의견을 운영자에게 메일로 알린다. {@code app.feedback.mail.enabled=true}일 때만 등록된다.
 * 보내지 못한 메일(앱 재시작, 발송 실패, 시간당 상한 초과)은 다시 보내지 않는다. 의견은 DB에 남고 알린 시각만 비어 있다(2026-12-18 결정).
 * 메일 제목·본문과 보낼지 여부는 {@link Feedback#pendingMail}이 정하고, 이 클래스는 순서만 조율한다.
 * 트랜잭션을 열지 않는다. SMTP가 느리면 그동안 DB 연결을 붙잡아 다른 요청이 연결을 기다리게 되기 때문이다.
 * 알린 시각은 저장소가 "비어 있을 때만" 기록하므로, 읽기와 기록 사이에 트랜잭션이 없어도 처음 시각이 남는다.
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "app.feedback.mail.enabled", havingValue = "true")
public class FeedbackNotificationService implements NotifyFeedbackUseCase {

    private final FeedbackStore feedbackStore;
    private final FeedbackRateLimit rateLimit;
    private final FeedbackMailSender mailSender;
    private final String subjectPrefix;

    /**
     * 저장소, 횟수 제한, 메일 발송기와 제목 접두어로 서비스를 만든다.
     *
     * @param feedbackStore 의견 저장소
     * @param rateLimit     시간당 메일 수 제한
     * @param mailSender    메일 발송기
     * @param subjectPrefix 제목 앞부분
     */
    public FeedbackNotificationService(
            FeedbackStore feedbackStore,
            FeedbackRateLimit rateLimit,
            FeedbackMailSender mailSender,
            @Value("${app.feedback.mail.subject-prefix:}") String subjectPrefix
    ) {
        this.feedbackStore = feedbackStore;
        this.rateLimit = rateLimit;
        this.mailSender = mailSender;
        this.subjectPrefix = subjectPrefix;
    }

    /**
     * 의견의 알림 메일을 보내고 알린 시각을 기록한다.
     * 의견이 없거나 이미 알렸거나 시간당 상한을 넘었으면 보내지 않는다. 발송에 실패하면 로그만 남기고 알린 시각을 비워 둔다.
     * 로그에는 의견 번호와 실패 종류만 남기고 사용자가 쓴 값은 남기지 않는다.
     *
     * @param feedbackId 저장한 의견의 번호
     */
    @Override
    public void notifyOperator(Long feedbackId) {
        Optional<Feedback> found = feedbackStore.findById(feedbackId);
        if (found.isEmpty()) {
            return;
        }
        Feedback feedback = found.get();
        Optional<FeedbackMail> mail = feedback.pendingMail(subjectPrefix);
        if (mail.isEmpty()) {
            return;
        }
        if (!rateLimit.tryAcquireMail()) {
            log.warn("FeedbackMailSkipped id={} reason=hourly-limit", feedbackId);
            return;
        }
        try {
            mailSender.send(mail.get());
        } catch (FeedbackMailSendException exception) {
            log.warn("FeedbackMailFailed id={} error={}", feedbackId, exception.reason());
            return;
        }
        feedback.markNotified(Instant.now());
        feedbackStore.recordNotified(feedback);
    }
}
