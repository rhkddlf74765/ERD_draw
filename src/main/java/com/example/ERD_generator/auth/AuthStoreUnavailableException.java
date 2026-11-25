package com.example.ERD_generator.auth;

/**
 * 인증 상태 저장소(Redis)에 접근하지 못해 로그인, 재발급, 로그아웃을 처리할 수 없음을 알린다.
 * 토큰이 틀린 경우(401)와 구분해야 프론트가 이 상황을 로그아웃으로 처리하지 않는다. 응답은 503이다.
 */
public class AuthStoreUnavailableException extends RuntimeException {

    /**
     * 원인 예외로 만든다. 원인은 로그에만 남기고 응답에는 넣지 않는다.
     *
     * @param cause 연결 실패, 제한 시간 초과 등 Redis 접근 예외
     */
    public AuthStoreUnavailableException(Throwable cause) {
        super("authentication store is unavailable", cause);
    }
}
