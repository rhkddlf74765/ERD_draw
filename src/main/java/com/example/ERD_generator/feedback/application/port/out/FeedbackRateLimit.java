package com.example.ERD_generator.feedback.application.port.out;

import com.example.ERD_generator.feedback.application.FeedbackRateLimitedException;

/**
 * 의견 보내기와 알림 메일의 횟수를 세는 출력 포트. 어디에 세는지(Redis 등)는 어댑터가 정한다.
 * 세는 곳에 접근하지 못하면 제한하지 않는다. 의견을 잃는 쪽이 잠시 제한이 풀리는 쪽보다 손해이기 때문이다.
 */
public interface FeedbackRateLimit {

    /**
     * 한 IP가 보낸 의견 한 건을 센다. 저장하기 전에 부른다.
     *
     * @param clientIp 요청한 클라이언트 IP
     * @throws FeedbackRateLimitedException 집계 기간 안에 한도에 도달한 경우
     */
    void recordSubmission(String clientIp);

    /**
     * 알림 메일 한 통을 보내도 되는지 확인하고 센다. 모든 의견을 합쳐 한 시간 단위로 센다.
     *
     * @return 이번 시간의 상한 안이면 true
     */
    boolean tryAcquireMail();
}
