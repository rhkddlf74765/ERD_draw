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
    CROSS_SITE_BLOCKED
}
