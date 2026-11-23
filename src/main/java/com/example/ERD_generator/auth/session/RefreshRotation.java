package com.example.ERD_generator.auth.session;

/**
 * Refresh 토큰 회전 결과.
 *
 * @param status 판정 결과
 * @param userId 세션의 사용자 ID. 세션이 없으면 null
 * @param token  새 토큰. {@link RefreshRotationStatus#ROTATED}일 때만 값이 있다
 */
public record RefreshRotation(RefreshRotationStatus status, Long userId, RefreshToken token) {
}
