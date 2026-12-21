package com.example.ERD_generator.feedback.adapter.out.redis;

import com.example.ERD_generator.feedback.application.FeedbackRateLimitedException;
import com.example.ERD_generator.feedback.application.port.out.FeedbackRateLimit;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

/**
 * IP별로 의견 보내기 횟수를 Redis에 세어 자동으로 대량 전송하는 요청을 막고, 알림 메일의 시간당 발송 수를 제한한다.
 * 로그인 시도 제한과 같은 고정 기간 집계 스크립트를 쓴다.
 * 키는 Redis 계정 권한(키 이름 {@code auth:*}만 허용)에 맞춰 {@code auth:} 아래에 둔다.
 */
@Slf4j
@Component
class RedisFeedbackRateLimiter implements FeedbackRateLimit {

    private static final String KEY_PREFIX = "auth:rate:feedback:";
    private static final String MAIL_KEY = "auth:rate:feedback-mail";
    private static final Duration MAIL_WINDOW = Duration.ofHours(1);
    private static final RedisScript<Long> COUNT_SCRIPT =
            RedisScript.of(new ClassPathResource("redis/login-attempt.lua"), Long.class);

    private final StringRedisTemplate redisTemplate;
    private final int maxRequests;
    private final Duration window;
    private final int maxMailsPerHour;

    /**
     * 제한 정책으로 어댑터를 만든다.
     *
     * @param redisTemplate Redis 접근 템플릿
     * @param maxRequests   집계 기간 안에 한 IP가 보낼 수 있는 의견 수
     * @param window          첫 의견부터 횟수를 세는 기간. 지나면 횟수가 사라진다
     * @param maxMailsPerHour 한 시간에 보낼 수 있는 알림 메일 수(모든 의견 합계)
     */
    RedisFeedbackRateLimiter(
            StringRedisTemplate redisTemplate,
            @Value("${app.feedback.limit.max-requests:10}") int maxRequests,
            @Value("${app.feedback.limit.window:10m}") Duration window,
            @Value("${app.feedback.mail.max-per-hour:30}") int maxMailsPerHour
    ) {
        this.redisTemplate = redisTemplate;
        this.maxRequests = maxRequests;
        this.window = window;
        this.maxMailsPerHour = maxMailsPerHour;
    }

    /**
     * 의견 한 건을 센다. 저장하기 전에 호출한다.
     * Redis에 접근하지 못하면 제한하지 않고 통과시킨다. 의견은 길이가 제한되고 로그인과 달리 대입할 비밀이 없어,
     * 장애 동안 잠시 제한이 풀리는 것보다 사용자의 의견을 잃는 쪽이 더 손해이기 때문이다.
     *
     * @param clientIp 요청한 클라이언트 IP
     * @throws FeedbackRateLimitedException 집계 기간 안에 한도에 도달한 경우
     */
    @Override
    public void recordSubmission(String clientIp) {
        Long retryAfterMillis = count(KEY_PREFIX + sha256(clientIp), maxRequests, window);
        if (retryAfterMillis != null && retryAfterMillis > 0) {
            throw new FeedbackRateLimitedException(Duration.ofMillis(retryAfterMillis));
        }
    }

    /**
     * 알림 메일 한 통을 보내도 되는지 확인하고 센다. 모든 의견을 합쳐 한 시간 단위로 센다.
     * Redis에 접근하지 못하면 보내도 되는 것으로 본다. 의견 보내기 자체가 IP별로 제한되어 있어 한꺼번에 몰리는 양이 한정되기 때문이다.
     *
     * @return 이번 시간의 상한 안이면 true
     */
    @Override
    public boolean tryAcquireMail() {
        Long retryAfterMillis = count(MAIL_KEY, maxMailsPerHour, MAIL_WINDOW);
        return retryAfterMillis == null || retryAfterMillis <= 0;
    }

    /**
     * 고정 기간 집계 스크립트로 한 번을 센다.
     *
     * @param key   Redis 키
     * @param max   기간 안에 허용하는 횟수
     * @param range 첫 번째부터 세는 기간
     * @return 허용이면 0, 한도에 도달했으면 남은 시간(밀리초), Redis에 접근하지 못했으면 null
     */
    private Long count(String key, int max, Duration range) {
        try {
            return redisTemplate.execute(
                    COUNT_SCRIPT,
                    List.of(key),
                    String.valueOf(max),
                    String.valueOf(range.toMillis())
            );
        } catch (DataAccessException exception) {
            log.warn("FeedbackRateLimitSkipped: {}", String.valueOf(exception.getCause()));
            return null;
        }
    }

    /**
     * Redis에 IP 원문이 남지 않도록 해시한다.
     *
     * @param value 해시할 문자열
     * @return 16진수 SHA-256 해시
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
