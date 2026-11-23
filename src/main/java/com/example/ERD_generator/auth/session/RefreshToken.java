package com.example.ERD_generator.auth.session;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 기기별 Refresh 토큰 값 객체. 형식은 {@code <세션 ID>.<256비트 난수>}이다.
 * 세션 ID로 저장소의 세션을 찾고, 난수 부분의 해시로 현재 토큰인지 판정한다.
 */
public final class RefreshToken {

    private static final int SECRET_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern FORMAT = Pattern.compile(
            "^([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})\\.([A-Za-z0-9_-]{43})$");

    private final String sessionId;
    private final String secret;

    /**
     * 검증된 세션 ID와 난수로 토큰을 만든다.
     *
     * @param sessionId 세션 ID
     * @param secret    Base64URL로 인코딩한 난수
     */
    private RefreshToken(String sessionId, String secret) {
        this.sessionId = sessionId;
        this.secret = secret;
    }

    /**
     * 새 세션에 쓸 토큰을 만든다.
     *
     * @return 새 세션 ID와 새 난수를 가진 토큰
     */
    public static RefreshToken generate() {
        return new RefreshToken(UUID.randomUUID().toString(), randomSecret());
    }

    /**
     * 쿠키 값을 토큰으로 해석한다. 형식이 맞지 않는 값은 저장소에 조회하지 않도록 빈 값으로 돌려준다.
     *
     * @param value 쿠키 값
     * @return 형식이 맞으면 토큰, 아니면 빈 값
     */
    public static Optional<RefreshToken> parse(String value) {
        if (value == null) {
            return Optional.empty();
        }

        Matcher matcher = FORMAT.matcher(value);
        if (!matcher.matches()) {
            return Optional.empty();
        }
        return Optional.of(new RefreshToken(matcher.group(1), matcher.group(2)));
    }

    /**
     * 같은 세션에서 회전할 다음 토큰을 만든다.
     *
     * @return 세션 ID는 같고 난수만 새로운 토큰
     */
    public RefreshToken next() {
        return new RefreshToken(sessionId, randomSecret());
    }

    /**
     * 세션 ID를 돌려준다.
     *
     * @return 세션 ID
     */
    public String sessionId() {
        return sessionId;
    }

    /**
     * 쿠키에 담을 토큰 원문을 돌려준다.
     *
     * @return {@code <세션 ID>.<난수>} 형식의 문자열
     */
    public String value() {
        return sessionId + "." + secret;
    }

    /**
     * 저장소에 넣을 SHA-256 해시를 계산한다. 저장소가 유출되어도 토큰 원문을 알 수 없게 한다.
     *
     * @return 소문자 16진수 해시
     * @throws IllegalStateException JVM이 SHA-256을 지원하지 않는 경우
     */
    public String hash() {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(secret.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    /**
     * 로그에 토큰 원문이 남지 않도록 세션 ID만 보여 준다.
     *
     * @return 난수를 가린 문자열
     */
    @Override
    public String toString() {
        return "RefreshToken[sessionId=" + sessionId + ", secret=***]";
    }

    /**
     * 256비트 난수를 Base64URL 문자열로 만든다.
     *
     * @return 패딩 없는 43자 문자열
     */
    private static String randomSecret() {
        byte[] bytes = new byte[SECRET_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
