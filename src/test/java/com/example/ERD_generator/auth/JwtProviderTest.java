package com.example.ERD_generator.auth;

import com.example.ERD_generator.auth.session.RefreshToken;
import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.user.Role;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Base64;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

@UnitTest
@DisplayName("Access JWT")
class JwtProviderTest {

    private static final byte[] KEY_BYTES =
            "test-only-jwt-signing-key-with-enough-length-for-hs512-algorithm".getBytes(StandardCharsets.UTF_8);
    private static final String SECRET = Base64.getEncoder().encodeToString(KEY_BYTES);
    private static final Key KEY = Keys.hmacShaKeyFor(KEY_BYTES);
    private static final long ONE_MINUTE = 60_000;

    private final JwtProvider provider = new JwtProvider(SECRET, ONE_MINUTE);

    private JwtBuilder validBuilder() {
        return Jwts.builder()
                .setSubject("7")
                .setIssuer("erd-draw")
                .setAudience("erd-draw-web")
                .claim("typ", "access")
                .claim("role", "USER")
                .setExpiration(new Date(System.currentTimeMillis() + ONE_MINUTE));
    }

    @Test
    @DisplayName("발급한 토큰을 검증하면 사용자 ID와 역할을 얻는다")
    void parsesIssuedToken() {
        // given
        String token = provider.createAccessToken(7L, Role.ADMIN);

        // when
        AccessTokenClaims claims = provider.parseAccessToken(token).orElseThrow();

        // then
        assertThat(claims).isEqualTo(new AccessTokenClaims(7L, Role.ADMIN));
    }

    @Test
    @DisplayName("같은 조건으로 직접 서명한 토큰은 통과한다")
    void acceptsValidHandBuiltToken() {
        // given
        String token = validBuilder().signWith(KEY, SignatureAlgorithm.HS256).compact();

        // when & then
        assertThat(provider.parseAccessToken(token)).isPresent();
    }

    @Test
    @DisplayName("만료된 토큰은 거부한다")
    void rejectsExpiredToken() {
        // given
        String token = new JwtProvider(SECRET, -ONE_MINUTE).createAccessToken(7L, Role.USER);

        // when & then
        assertThat(provider.parseAccessToken(token)).isEmpty();
    }

    @Test
    @DisplayName("다른 키로 서명한 토큰은 거부한다")
    void rejectsTokenSignedWithOtherKey() {
        // given
        Key otherKey = Keys.hmacShaKeyFor("another-test-key-with-at-least-32-bytes!".getBytes(StandardCharsets.UTF_8));
        String token = validBuilder().signWith(otherKey, SignatureAlgorithm.HS256).compact();

        // when & then
        assertThat(provider.parseAccessToken(token)).isEmpty();
    }

    @Test
    @DisplayName("유효한 토큰은 인증 정보와 함께 VALID로 판별한다")
    void verifiesValidToken() {
        // given
        String token = provider.createAccessToken(7L, Role.USER);

        // when
        AccessTokenVerification verification = provider.verifyAccessToken(token);

        // then
        assertThat(verification).isEqualTo(AccessTokenVerification.valid(new AccessTokenClaims(7L, Role.USER)));
    }

    @Test
    @DisplayName("이 서버의 키로 서명된 만료 토큰은 EXPIRED로 판별한다")
    void verifiesExpiredToken() {
        // given
        String token = new JwtProvider(SECRET, -ONE_MINUTE).createAccessToken(7L, Role.USER);

        // when
        AccessTokenVerification verification = provider.verifyAccessToken(token);

        // then
        assertThat(verification.status()).isEqualTo(AccessTokenVerification.Status.EXPIRED);
    }

    @Test
    @DisplayName("다른 키로 서명한 만료 토큰은 만료가 아니라 INVALID로 판별한다")
    void verifiesExpiredTokenSignedWithOtherKeyAsInvalid() {
        // given
        Key otherKey = Keys.hmacShaKeyFor("another-test-key-with-at-least-32-bytes!".getBytes(StandardCharsets.UTF_8));
        String token = validBuilder()
                .setExpiration(new Date(System.currentTimeMillis() - ONE_MINUTE))
                .signWith(otherKey, SignatureAlgorithm.HS256)
                .compact();

        // when
        AccessTokenVerification verification = provider.verifyAccessToken(token);

        // then
        assertThat(verification.status()).isEqualTo(AccessTokenVerification.Status.INVALID);
    }

    @Test
    @DisplayName("서명 없는 토큰은 거부한다")
    void rejectsUnsignedToken() {
        // given
        String token = validBuilder().compact();

        // when & then
        assertThat(provider.parseAccessToken(token)).isEmpty();
    }

    @Test
    @DisplayName("같은 키라도 HS256이 아닌 알고리즘으로 서명한 토큰은 거부한다")
    void rejectsOtherAlgorithm() {
        // given
        String token = validBuilder().signWith(KEY, SignatureAlgorithm.HS512).compact();

        // when & then
        assertThat(provider.parseAccessToken(token)).isEmpty();
    }

    @Test
    @DisplayName("토큰 종류가 access가 아니면 거부한다")
    void rejectsOtherTokenType() {
        // given
        String token = validBuilder().claim("typ", "refresh").signWith(KEY, SignatureAlgorithm.HS256).compact();

        // when & then
        assertThat(provider.parseAccessToken(token)).isEmpty();
    }

    @Test
    @DisplayName("발급자가 다르면 거부한다")
    void rejectsOtherIssuer() {
        // given
        String token = validBuilder().setIssuer("other").signWith(KEY, SignatureAlgorithm.HS256).compact();

        // when & then
        assertThat(provider.parseAccessToken(token)).isEmpty();
    }

    @Test
    @DisplayName("대상이 다르면 거부한다")
    void rejectsOtherAudience() {
        // given
        String token = validBuilder().setAudience("other").signWith(KEY, SignatureAlgorithm.HS256).compact();

        // when & then
        assertThat(provider.parseAccessToken(token)).isEmpty();
    }

    @Test
    @DisplayName("이메일을 subject로 쓰던 이전 형식의 토큰은 거부한다")
    void rejectsLegacyEmailSubject() {
        // given
        String token = validBuilder().setSubject("alice@example.com").signWith(KEY, SignatureAlgorithm.HS256).compact();

        // when & then
        assertThat(provider.parseAccessToken(token)).isEmpty();
    }

    @Test
    @DisplayName("없는 역할이 담긴 토큰은 거부한다")
    void rejectsUnknownRole() {
        // given
        String token = validBuilder().claim("role", "SUPERUSER").signWith(KEY, SignatureAlgorithm.HS256).compact();

        // when & then
        assertThat(provider.parseAccessToken(token)).isEmpty();
    }

    @Test
    @DisplayName("역할이 없는 토큰은 거부한다")
    void rejectsMissingRole() {
        // given
        String token = Jwts.builder()
                .setSubject("7")
                .setIssuer("erd-draw")
                .setAudience("erd-draw-web")
                .claim("typ", "access")
                .setExpiration(new Date(System.currentTimeMillis() + ONE_MINUTE))
                .signWith(KEY, SignatureAlgorithm.HS256)
                .compact();

        // when & then
        assertThat(provider.parseAccessToken(token)).isEmpty();
    }

    @Test
    @DisplayName("Refresh 토큰을 Access 토큰으로 쓸 수 없다")
    void rejectsRefreshTokenAsAccessToken() {
        // given
        String refreshToken = RefreshToken.generate().value();

        // when & then
        assertThat(provider.parseAccessToken(refreshToken)).isEmpty();
    }
}
