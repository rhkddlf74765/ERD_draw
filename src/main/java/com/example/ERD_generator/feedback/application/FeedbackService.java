package com.example.ERD_generator.feedback.application;

import com.example.ERD_generator.feedback.application.port.in.SubmitFeedbackUseCase;
import com.example.ERD_generator.feedback.application.port.out.FeedbackRateLimit;
import com.example.ERD_generator.feedback.application.port.out.FeedbackStore;
import com.example.ERD_generator.feedback.domain.Feedback;
import com.example.ERD_generator.feedback.domain.FeedbackContent;
import com.example.ERD_generator.feedback.domain.FeedbackSender;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 사용자가 보낸 의견을 받아 저장하고, 저장했다는 이벤트를 발행한다.
 */
@Service
@RequiredArgsConstructor
public class FeedbackService implements SubmitFeedbackUseCase {

    private final FeedbackStore feedbackStore;
    private final FeedbackRateLimit rateLimit;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 보낸 횟수를 센 뒤 의견을 검증해 저장하고, 저장했다는 이벤트({@link FeedbackSubmitted})를 발행한다.
     * 규칙을 어긴 의견도 횟수에 넣는다. 잘못된 요청을 반복해 보내는 것도 막아야 하기 때문이다.
     * 이벤트는 커밋 뒤에 처리되므로(알림 메일), 저장이 롤백되면 알림도 나가지 않는다.
     *
     * @param content  화면이 보낸 의견 내용
     * @param sender   보낸 회원, 또는 비회원
     * @param clientIp 요청한 클라이언트 IP
     * @return 저장한 의견의 번호
     * @throws FeedbackRateLimitedException 같은 IP가 집계 기간 안에 한도만큼 보낸 경우
     * @throws IllegalArgumentException     의견 규칙({@link Feedback#submit})을 어긴 경우
     */
    @Override
    @Transactional
    public Long submit(FeedbackContent content, FeedbackSender sender, String clientIp) {
        rateLimit.recordSubmission(clientIp);
        Long feedbackId = feedbackStore.save(Feedback.submit(content, sender, Instant.now()));
        eventPublisher.publishEvent(new FeedbackSubmitted(feedbackId));
        return feedbackId;
    }
}
