package com.example.ERD_generator.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

/**
 * 이메일별 로그인 실패 횟수를 Redis에 세어 비밀번호 대입을 늦춘다.
 * 가입 여부와 관계없이 같은 규칙을 적용해, 응답 차이로 가입된 이메일을 알아낼 수 없게 한다.
 * IP 기준 제한은 실제 클라이언트 IP를 알 수 있는 리버스 프록시(nginx)에서 한다.
 */
@Component
public class LoginAttemptLimiter {

    private static final String KEY_PREFIX = "auth:rate:login:";
    private static final RedisScript<Long> ATTEMPT_SCRIPT =
            RedisScript.of(new ClassPathResource("redis/login-attempt.lua"), Long.class);

    private final StringRedisTemplate redisTemplate;
    private final int maxAttempts;
    private final Duration window;

    /**
     * 제한 정책으로 limiter를 만든다.
     *
     * @param redisTemplate Redis 접근 템플릿
     * @param maxAttempts   집계 기간 안에 허용하는 연속 실패 횟수
     * @param window        첫 실패부터 횟수를 세는 기간. 지나면 횟수가 사라진다
     */
    public LoginAttemptLimiter(
            StringRedisTemplate redisTemplate,
            @Value("${app.auth.login-limit.max-attempts:10}") int maxAttempts,
            @Value("${app.auth.login-limit.window:10m}") Duration window
    ) {
        this.redisTemplate = redisTemplate;
        this.maxAttempts = maxAttempts;
        this.window = window;
    }

    /**
     * 로그인 시도 한 번을 기록한다. 비밀번호를 확인하기 전에 호출한다.
     * 확인 뒤에 세면 동시에 보낸 요청이 모두 한도 검사를 통과하므로, 먼저 세고 성공하면 {@link #reset}으로 지운다.
     *
     * Redis에 접근하지 못하면 제한을 건너뛰지 않고 실패시킨다. 장애 중에 대입 시도가 무제한으로 허용되면 안 되기 때문이다.
     *
     * @param email 제출된 이메일
     * @throws LoginRateLimitedException     연속 실패가 한도에 도달한 경우
     * @throws AuthStoreUnavailableException Redis에 접근하지 못한 경우
     */
    public void recordAttempt(String email) {
        Long retryAfterMillis;
        try {
            retryAfterMillis = redisTemplate.execute(
                    ATTEMPT_SCRIPT,
                    List.of(key(email)),
                    String.valueOf(maxAttempts),
                    String.valueOf(window.toMillis())
            );
        } catch (DataAccessException exception) {
            throw new AuthStoreUnavailableException(exception);
        }

        if (retryAfterMillis != null && retryAfterMillis > 0) {
            throw new LoginRateLimitedException(Duration.ofMillis(retryAfterMillis));
        }
    }

    /**
     * 로그인에 성공한 이메일의 시도 횟수를 지운다.
     *
     * @param email 로그인에 성공한 이메일
     * @throws AuthStoreUnavailableException Redis에 접근하지 못한 경우
     */
    public void reset(String email) {
        try {
            redisTemplate.delete(key(email));
        } catch (DataAccessException exception) {
            throw new AuthStoreUnavailableException(exception);
        }
    }

    /**
     * 이메일의 Redis 키를 만든다.
     * 대소문자와 앞뒤 공백을 바꿔 한도를 우회하지 못하게 정규화하고,
     * Redis에 이메일 원문이 남지 않도록 해시한다.
     *
     * @param email 제출된 이메일
     * @return Redis 키
     */
    private String key(String email) {
        return KEY_PREFIX + sha256(normalize(email));
    }

    /**
     * 로그에 남길 계정 식별값을 만든다. 시도 제한 키와 같은 해시의 앞 8자리다.
     * 이메일 원문 없이 같은 계정에 대한 반복 시도를 셀 수 있게 하고, 시도 제한과 같은 정규화를 거쳐
     * 대소문자만 바꾼 입력도 같은 계정으로 묶는다.
     *
     * @param email 제출된 이메일
     * @return 정규화한 이메일의 SHA-256 16진수 앞 8자리
     */
    public static String accountFingerprint(String email) {
        return sha256(normalize(email)).substring(0, 8);
    }

    /**
     * 대소문자와 앞뒤 공백을 바꿔 한도를 우회하지 못하게 이메일을 정규화한다.
     *
     * @param email 제출된 이메일
     * @return 앞뒤 공백을 지우고 소문자로 바꾼 이메일
     */
    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * 문자열의 SHA-256 해시를 16진수로 돌려준다.
     *
     * @param value 해시할 문자열
     * @return 16진수 해시
     * @throws IllegalStateException JVM이 SHA-256을 지원하지 않는 경우
     */
    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
