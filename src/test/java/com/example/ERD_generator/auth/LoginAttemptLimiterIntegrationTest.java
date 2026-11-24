package com.example.ERD_generator.auth;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("로그인 시도 제한")
class LoginAttemptLimiterIntegrationTest extends AbstractIntegrationTest {

    private static final int MAX_ATTEMPTS = 10;
    private static final Duration WINDOW = Duration.ofMinutes(10);

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private LoginAttemptLimiter limiter;

    /**
     * 다른 테스트의 횟수와 섞이지 않도록 매번 새 이메일을 만든다.
     *
     * @return 새 이메일
     */
    private String newEmail() {
        return "limit-" + UUID.randomUUID() + "@example.com";
    }

    /**
     * 같은 이메일로 여러 번 시도한다.
     *
     * @param target 시도할 limiter
     * @param email  이메일
     * @param times  시도 횟수
     */
    private void attempt(LoginAttemptLimiter target, String email, int times) {
        for (int i = 0; i < times; i++) {
            target.recordAttempt(email);
        }
    }

    /**
     * 정규화한 이메일의 SHA-256으로 키를 만든다. 구현과 독립적으로 계산해 키 규칙을 검증한다.
     *
     * @param email 이메일
     * @return 기대하는 Redis 키
     * @throws Exception SHA-256을 쓸 수 없는 경우
     */
    private String keyOf(String email) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(email.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
        return "auth:rate:login:" + HexFormat.of().formatHex(hash);
    }

    @Nested
    @DisplayName("집계")
    class Count {

        @Test
        @DisplayName("한도까지의 시도는 허용한다")
        void allowsUpToLimit() {
            // given
            String email = newEmail();

            // when & then
            assertThatCode(() -> attempt(limiter, email, MAX_ATTEMPTS)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("한도에 도달한 뒤의 시도는 남은 시간과 함께 거절한다")
        void rejectsAfterLimit() {
            // given
            String email = newEmail();
            attempt(limiter, email, MAX_ATTEMPTS);

            // when & then
            assertThatThrownBy(() -> limiter.recordAttempt(email))
                    .isInstanceOfSatisfying(LoginRateLimitedException.class, exception ->
                            assertThat(exception.retryAfter()).isPositive().isLessThanOrEqualTo(WINDOW));
        }

        @Test
        @DisplayName("거절된 시도는 집계 기간을 늘리지 않는다")
        void rejectedAttemptDoesNotExtendWindow() throws Exception {
            // given
            String email = newEmail();
            attempt(limiter, email, MAX_ATTEMPTS);
            String key = keyOf(email);
            long before = redisTemplate.getExpire(key, TimeUnit.MILLISECONDS);

            // when
            assertThatThrownBy(() -> limiter.recordAttempt(email)).isInstanceOf(LoginRateLimitedException.class);

            // then
            assertThat(redisTemplate.getExpire(key, TimeUnit.MILLISECONDS)).isLessThanOrEqualTo(before);
        }

        @Test
        @DisplayName("대소문자와 앞뒤 공백이 달라도 같은 이메일로 센다")
        void normalizesEmail() {
            // given
            String email = newEmail();
            attempt(limiter, email, MAX_ATTEMPTS);

            // when & then
            assertThatThrownBy(() -> limiter.recordAttempt("  " + email.toUpperCase() + " "))
                    .isInstanceOf(LoginRateLimitedException.class);
        }

        @Test
        @DisplayName("다른 이메일의 시도는 서로 영향을 주지 않는다")
        void separatesEmails() {
            // given
            attempt(limiter, newEmail(), MAX_ATTEMPTS);

            // when & then
            assertThatCode(() -> limiter.recordAttempt(newEmail())).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("Redis 키에 이메일 원문 대신 정규화한 이메일의 해시를 쓴다")
        void hashesEmailInKey() throws Exception {
            // given
            String email = newEmail();

            // when
            limiter.recordAttempt(" " + email.toUpperCase() + " ");

            // then
            assertThat(redisTemplate.opsForValue().get(keyOf(email))).isEqualTo("1");
        }
    }

    @Nested
    @DisplayName("해제")
    class Release {

        @Test
        @DisplayName("성공해서 초기화하면 다시 한도만큼 시도할 수 있다")
        void resetClearsCount() {
            // given
            String email = newEmail();
            attempt(limiter, email, MAX_ATTEMPTS);

            // when
            limiter.reset(email);

            // then
            assertThatCode(() -> attempt(limiter, email, MAX_ATTEMPTS)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("집계 기간이 지나면 다시 시도할 수 있다")
        void expiresAfterWindow() throws InterruptedException {
            // given
            LoginAttemptLimiter shortWindow = new LoginAttemptLimiter(redisTemplate, 2, Duration.ofMillis(300));
            String email = newEmail();
            attempt(shortWindow, email, 2);

            // when
            Thread.sleep(500);

            // then
            assertThatCode(() -> shortWindow.recordAttempt(email)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("만료 시간이 없는 키가 남아 있어도 영구히 잠기지 않는다")
        void restoresMissingExpiry() throws Exception {
            // given
            String email = newEmail();
            String key = keyOf(email);
            redisTemplate.opsForValue().set(key, String.valueOf(MAX_ATTEMPTS));

            // when
            assertThatThrownBy(() -> limiter.recordAttempt(email)).isInstanceOf(LoginRateLimitedException.class);

            // then
            assertThat(redisTemplate.getExpire(key, TimeUnit.MILLISECONDS)).isPositive();
        }
    }

    @Nested
    @DisplayName("동시성")
    class Concurrency {

        @Test
        @DisplayName("동시에 시도해도 한도보다 많이 허용하지 않는다")
        void neverAllowsMoreThanLimit() throws Exception {
            // given
            String email = newEmail();
            int requests = 64;
            ExecutorService executor = Executors.newFixedThreadPool(32);
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Boolean>> futures = new ArrayList<>();
            for (int i = 0; i < requests; i++) {
                futures.add(executor.submit(() -> {
                    start.await();
                    try {
                        limiter.recordAttempt(email);
                        return true;
                    } catch (LoginRateLimitedException exception) {
                        return false;
                    }
                }));
            }

            // when
            start.countDown();
            long allowed = 0;
            for (Future<Boolean> future : futures) {
                if (future.get(10, TimeUnit.SECONDS)) {
                    allowed++;
                }
            }
            executor.shutdown();

            // then
            assertThat(allowed).isEqualTo(MAX_ATTEMPTS);
        }
    }
}
