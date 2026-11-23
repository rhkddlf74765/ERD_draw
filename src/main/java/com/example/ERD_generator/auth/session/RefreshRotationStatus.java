package com.example.ERD_generator.auth.session;

/**
 * 제출된 Refresh 토큰의 판정 결과.
 */
public enum RefreshRotationStatus {
    /** 현재 토큰이라 새 토큰으로 회전했다. */
    ROTATED,
    /** 방금 회전된 직전 토큰이다. 다른 탭의 동시 요청으로 보고 새 토큰을 주지 않는다. */
    GRACE,
    /** 과거 토큰이 다시 쓰여 탈취로 판단하고 세션을 삭제했다. */
    REUSE_DETECTED,
    /** 세션이 없다. 만료되었거나 이미 폐기되었다. */
    NOT_FOUND
}
