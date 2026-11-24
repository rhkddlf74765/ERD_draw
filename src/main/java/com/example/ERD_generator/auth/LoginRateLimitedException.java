package com.example.ERD_generator.auth;

import java.time.Duration;

/**
 * 같은 이메일의 로그인 실패가 한도에 도달해 비밀번호를 확인하지 않고 거절했음을 알린다.
 * 잘못된 입력({@link IllegalArgumentException})과 구분해야 화면이 "다시 시도할 시간"을 안내할 수 있다.
 */
public class LoginRateLimitedException extends RuntimeException {

    private final Duration retryAfter;

    /**
     * 다시 시도할 수 있을 때까지 남은 시간으로 예외를 만든다.
     *
     * @param retryAfter 남은 시간
     */
    public LoginRateLimitedException(Duration retryAfter) {
        super("too many failed login attempts");
        this.retryAfter = retryAfter;
    }

    /**
     * 다시 시도할 수 있을 때까지 남은 시간을 돌려준다.
     *
     * @return 남은 시간
     */
    public Duration retryAfter() {
        return retryAfter;
    }
}
