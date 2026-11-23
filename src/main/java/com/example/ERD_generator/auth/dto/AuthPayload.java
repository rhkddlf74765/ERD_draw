package com.example.ERD_generator.auth.dto;

/**
 * 로그인 결과. 토큰은 컨트롤러가 쿠키로 내려보내고 응답 본문에는 넣지 않는다.
 *
 * @param accessToken  Access JWT
 * @param refreshToken 이 기기의 Refresh 토큰 원문
 * @param response     사용자 정보
 */
public record AuthPayload(
        String accessToken,
        String refreshToken,
        AuthResponse response
) {
}
