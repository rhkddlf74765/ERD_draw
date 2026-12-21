package com.example.ERD_generator.feedback.adapter.in.event;

import com.example.ERD_generator.feedback.application.FeedbackNotificationService;
import com.example.ERD_generator.feedback.application.FeedbackSubmitted;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 의견 저장이 커밋되면 운영자 알림을 시작한다. {@code app.feedback.mail.enabled=true}일 때만 등록된다.
 * 커밋 뒤 다른 스레드에서 처리하므로, 메일 서버가 느려도 의견 보내기 응답은 기다리지 않고, 저장이 롤백되면 알리지 않는다.
 */
@Component
@EnableAsync
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.feedback.mail.enabled", havingValue = "true")
public class FeedbackMailListener {

    private final FeedbackNotificationService notificationService;

    /**
     * 저장한 의견을 운영자에게 알린다.
     *
     * @param event 저장한 의견의 번호
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSubmitted(FeedbackSubmitted event) {
        notificationService.notifyOperator(event.feedbackId());
    }
}
