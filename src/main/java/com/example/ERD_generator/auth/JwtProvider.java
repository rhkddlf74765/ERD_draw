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

    private static final String DEFAULT_JWT_SECRET_BASE64 =
            "VGhpc0lzQVN1ZmZpY2llbnRseUxvbmdCYXNlNjRTZWNyZXRLZXlGb3JKV1QxMjM0NTY3ODkw";

    private final Key signingKey;
    private final long expirationTime;

    public JwtProvider(
            @Value("${app.auth.jwt-secret:" + DEFAULT_JWT_SECRET_BASE64 + "}") String secretKey,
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
