package com.example.ERD_generator.feedback.application.port.in;

import com.example.ERD_generator.feedback.application.FeedbackRateLimitedException;
import com.example.ERD_generator.feedback.domain.FeedbackContent;
import com.example.ERD_generator.feedback.domain.FeedbackSender;

/**
 * 사용자가 보낸 의견을 받는 입력 포트. 웹 어댑터가 부른다.
 */
public interface SubmitFeedbackUseCase {

    /**
     * 보낸 횟수를 센 뒤 의견을 검증해 저장한다. 저장이 커밋되면 운영자 알림이 시작된다.
     *
     * @param content  화면이 보낸 의견 내용
     * @param sender   보낸 회원, 또는 비회원
     * @param clientIp 요청한 클라이언트 IP
     * @return 저장한 의견의 번호
     * @throws FeedbackRateLimitedException 같은 IP가 집계 기간 안에 한도만큼 보낸 경우
     * @throws IllegalArgumentException     의견 규칙을 어긴 경우
     */
    Long submit(FeedbackContent content, FeedbackSender sender, String clientIp);
}
