package com.example.ERD_generator.auth;

import com.example.ERD_generator.user.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.io.DecodingException;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtProvider {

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
            @Value("${app.auth.jwt-expiration-millis:86400000}") long expirationTime
    ) {
        this.signingKey = createSigningKey(secretKey);
        this.expirationTime = expirationTime;
    }

    public String createToken(String email, Role role) {
        Claims claims = Jwts.claims().setSubject(email);
        claims.put("role", role.name());

        return Jwts.builder()
                .setClaims(claims)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expirationTime))
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    public String getEmail(String token) {
        return parseClaims(token).getSubject();
    }

    public boolean validateToken(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (Exception exception) {
            return false;
        }
    }

    private Claims parseClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(signingKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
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
