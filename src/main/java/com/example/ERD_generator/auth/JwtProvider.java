package com.example.ERD_generator.auth;

import com.example.ERD_generator.user.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.io.DecodingException;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtProvider {

    private static final String ISSUER = "erd-draw";
    private static final String AUDIENCE = "erd-draw-web";
    private static final String TOKEN_TYPE_CLAIM = "typ";
    private static final String ACCESS_TOKEN_TYPE = "access";
    private static final String ROLE_CLAIM = "role";

    private final Key signingKey;
    private final long expirationTime;

    /**
     * 설정된 서명 키로 JWT 발급·검증기를 만든다.
     * 서명 키에는 기본값을 두지 않는다. 값이 없으면 Spring이 설정 값을 찾지 못해 기동이 멈추므로,
     * 공개된 키로 조용히 실행되는 일이 없다 (운영에서는 환경변수 {@code JWT_SECRET_BASE64}로 넣는다).
     *
     * @param secretKey      서명 키. Base64이면 디코딩해서, 아니면 UTF-8 바이트 그대로 쓴다
     * @param expirationTime 토큰 유효 시간(밀리초)
     * @throws IllegalStateException 서명 키가 비어 있거나 32바이트보다 짧은 경우
     */
    public JwtProvider(
            @Value("${app.auth.jwt-secret}") String secretKey,
            @Value("${app.auth.jwt-expiration-millis:900000}") long expirationTime
    ) {
        this.signingKey = createSigningKey(secretKey);
        this.expirationTime = expirationTime;
    }

    /**
     * Access 토큰을 발급한다. 이메일 대신 변하지 않는 사용자 ID를 subject로 쓴다.
     *
     * @param userId 사용자 ID
     * @param role   사용자 역할
     * @return 서명된 JWT
     */
    public String createAccessToken(Long userId, Role role) {
        Date now = new Date();

        return Jwts.builder()
                .setSubject(userId.toString())
                .setIssuer(ISSUER)
                .setAudience(AUDIENCE)
                .claim(TOKEN_TYPE_CLAIM, ACCESS_TOKEN_TYPE)
                .claim(ROLE_CLAIM, role.name())
                .setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + expirationTime))
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * Access 토큰을 검증하고 인증에 필요한 값을 꺼낸다. DB를 조회하지 않는다.
     * 서명, 만료, 알고리즘, 발급자, 대상, 토큰 종류 중 하나라도 맞지 않으면 빈 값을 돌려준다.
     *
     * @param token 쿠키에서 읽은 JWT
     * @return 유효하면 사용자 ID와 역할, 아니면 빈 값
     */
    public Optional<AccessTokenClaims> parseAccessToken(String token) {
        return Optional.ofNullable(verifyAccessToken(token).claims());
    }

    /**
     * Access 토큰을 검증하고, 실패했으면 만료인지 위조·깨진 토큰인지 구분해 돌려준다. DB를 조회하지 않는다.
     * 라이브러리는 서명을 먼저 확인한 뒤 만료를 보므로, EXPIRED는 이 서버의 키로 서명된 토큰에만 나온다.
     * 만료 확인이 발급자·대상·토큰 종류 확인보다 먼저라, 서명이 맞고 만료된 토큰은 그 값과 관계없이 EXPIRED다.
     *
     * @param token 쿠키에서 읽은 JWT
     * @return 유효하면 VALID와 인증 정보, 만료면 EXPIRED, 그 밖의 실패는 INVALID
     */
    public AccessTokenVerification verifyAccessToken(String token) {
        try {
            Jws<Claims> jws = Jwts.parserBuilder()
                    .setSigningKey(signingKey)
                    .requireIssuer(ISSUER)
                    .requireAudience(AUDIENCE)
                    .require(TOKEN_TYPE_CLAIM, ACCESS_TOKEN_TYPE)
                    .build()
                    .parseClaimsJws(token);

            if (!SignatureAlgorithm.HS256.getValue().equals(jws.getHeader().getAlgorithm())) {
                return AccessTokenVerification.failed(AccessTokenVerification.Status.INVALID);
            }

            Claims claims = jws.getBody();
            Long userId = Long.valueOf(claims.getSubject());
            Role role = Role.valueOf(claims.get(ROLE_CLAIM, String.class));
            return AccessTokenVerification.valid(new AccessTokenClaims(userId, role));
        } catch (ExpiredJwtException exception) {
            return AccessTokenVerification.failed(AccessTokenVerification.Status.EXPIRED);
        } catch (JwtException | IllegalArgumentException | NullPointerException exception) {
            return AccessTokenVerification.failed(AccessTokenVerification.Status.INVALID);
        }
    }

    private Key createSigningKey(String configuredSecret) {
        String normalizedSecret = normalizeSecret(configuredSecret);
        byte[] secretBytes = decodeSecret(normalizedSecret);

        try {
            return Keys.hmacShaKeyFor(secretBytes);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "JWT secret must be at least 32 bytes after decoding. "
                            + "Check app.auth.jwt-secret or JWT_SECRET_BASE64.",
                    exception);
        }
    }

    private String normalizeSecret(String configuredSecret) {
        if (configuredSecret == null) {
            throw new IllegalStateException(
                    "JWT secret is not configured. Set app.auth.jwt-secret or JWT_SECRET_BASE64.");
        }

        String normalizedSecret = configuredSecret.trim();
        if ((normalizedSecret.startsWith("\"") && normalizedSecret.endsWith("\""))
                || (normalizedSecret.startsWith("'") && normalizedSecret.endsWith("'"))) {
            normalizedSecret = normalizedSecret.substring(1, normalizedSecret.length() - 1).trim();
        }

        if (normalizedSecret.isEmpty()) {
            throw new IllegalStateException(
                    "JWT secret is blank. Set app.auth.jwt-secret or JWT_SECRET_BASE64.");
        }

        return normalizedSecret;
    }

    private byte[] decodeSecret(String normalizedSecret) {
        try {
            return Decoders.BASE64.decode(normalizedSecret);
        } catch (IllegalArgumentException | DecodingException exception) {
            return normalizedSecret.getBytes(StandardCharsets.UTF_8);
        }
    }
}
