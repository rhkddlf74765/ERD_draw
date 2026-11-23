package com.example.ERD_generator.auth;

import com.example.ERD_generator.user.Role;

/**
 * 검증된 Access 토큰에서 꺼낸 인증 정보.
 *
 * @param userId 사용자 ID
 * @param role   토큰 발급 시점의 역할
 */
public record AccessTokenClaims(Long userId, Role role) {
}
