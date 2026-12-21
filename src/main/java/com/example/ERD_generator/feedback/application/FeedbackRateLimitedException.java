package com.example.ERD_generator.feedback.application;

import java.time.Duration;

/**
 * 한 IP가 집계 기간 안에 보낼 수 있는 의견 수를 넘었을 때 던진다. 429로 응답한다.
 */
public class FeedbackRateLimitedException extends RuntimeException {

    private final transient Duration retryAfter;

    /**
     * 다시 보낼 수 있을 때까지 남은 시간으로 예외를 만든다.
     *
     * @param retryAfter 다시 보낼 수 있을 때까지 남은 시간
     */
    public FeedbackRateLimitedException(Duration retryAfter) {
        super("Too many feedback requests");
        this.retryAfter = retryAfter;
    }

    /**
     * 다시 보낼 수 있을 때까지 남은 시간을 돌려준다.
     *
     * @return 남은 시간
     */
    public Duration retryAfter() {
        return retryAfter;
    }
}
