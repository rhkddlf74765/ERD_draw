package com.example.ERD_generator.auth.dto;

/**
 * 토큰 재발급 결과. 재사용 탐지로 세션을 삭제한 뒤 트랜잭션이 롤백되지 않도록 예외 대신 값으로 돌려준다.
 *
 * @param status       재발급 결과
 * @param accessToken  새 Access JWT. {@link Status#REFRESHED}일 때만 값이 있다
 * @param refreshToken 새 Refresh 토큰 원문. {@link Status#REFRESHED}일 때만 값이 있다
 */
public record TokenRefreshResult(Status status, String accessToken, String refreshToken) {

    /**
     * 재발급 결과의 종류.
     */
    public enum Status {
        /** 새 토큰을 발급했다. */
        REFRESHED,
        /** 다른 요청이 방금 재발급했다. 쿠키를 건드리지 않고 원래 요청을 다시 보내면 된다. */
        IN_PROGRESS,
        /** 토큰이 유효하지 않다. 다시 로그인해야 한다. */
        REJECTED
    }
}
