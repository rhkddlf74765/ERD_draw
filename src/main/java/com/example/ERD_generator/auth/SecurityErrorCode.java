package com.example.ERD_generator.auth;

/**
 * 보안 오류 로그에 남기는 고정 코드다.
 * 배포 후 로그를 코드별로 세기 위해 문자열을 흩어 쓰지 않고 이 목록에서만 고른다.
 */
public enum SecurityErrorCode {
    /** Access 토큰이 위조됐거나 깨짐 (만료와 토큰 없음은 정상 흐름이라 기록하지 않는다) */
    TOKEN_INVALID,
    /** 인증은 됐지만 권한이 없음 */
    ACCESS_DENIED,
    /** 쓰기 요청의 CSRF 토큰이 없거나 맞지 않음 */
    CSRF_REJECTED,
    /** 다른 출처에서 시작된 쓰기 요청 (Sec-Fetch-Site) */
    CROSS_SITE_BLOCKED,
    /** 로그인 실패 (이메일 또는 비밀번호가 맞지 않음) */
    LOGIN_FAILED,
    /** 연속 로그인 실패로 시도가 제한됨 (429) */
    LOGIN_RATE_LIMITED,
    /** 로그인 시도 기록 저장소(Redis)에 접근하지 못함 (503). 보안 이벤트가 아니라 장애라 ERROR로 남긴다 */
    AUTH_STORE_UNAVAILABLE,
    /** Refresh 토큰이 거부됨 (재사용, 폐기, 위조). 쿠키가 없는 경우는 정상 흐름이라 기록하지 않는다 */
    REFRESH_REJECTED
}
