package com.example.ERD_generator.auth;

/**
 * Access 토큰 검증 결과. 실패했을 때 만료인지, 위조·깨진 토큰인지 구분해 전달한다.
 * 만료는 프론트가 조용히 재발급하는 정상 흐름이고, 위조·깨진 토큰은 기록해야 할 보안 이벤트라 둘을 나눈다.
 *
 * @param status 검증 결과
 * @param claims 유효할 때의 인증 정보. 유효하지 않으면 null
 */
public record AccessTokenVerification(Status status, AccessTokenClaims claims) {

    public enum Status {
        /** 서명과 모든 검사를 통과함 */
        VALID,
        /** 서명은 맞지만 만료됨 */
        EXPIRED,
        /** 서명, 형식, 알고리즘, 발급자, 대상, 토큰 종류 중 하나가 맞지 않음 */
        INVALID
    }

    /**
     * 유효한 토큰의 결과를 만든다.
     *
     * @param claims 토큰에서 꺼낸 인증 정보
     * @return VALID 결과
     */
    public static AccessTokenVerification valid(AccessTokenClaims claims) {
        return new AccessTokenVerification(Status.VALID, claims);
    }

    /**
     * 실패한 검증의 결과를 만든다.
     *
     * @param status 실패 이유 (EXPIRED 또는 INVALID)
     * @return 인증 정보 없는 결과
     */
    public static AccessTokenVerification failed(Status status) {
        return new AccessTokenVerification(status, null);
    }
}
