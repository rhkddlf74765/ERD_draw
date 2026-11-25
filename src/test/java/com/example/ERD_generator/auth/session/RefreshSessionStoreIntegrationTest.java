package com.example.ERD_generator.auth.session;

import com.example.ERD_generator.support.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Refresh 세션 저장소")
class RefreshSessionStoreIntegrationTest extends AbstractIntegrationTest {

    private static final AtomicLong USER_IDS = new AtomicLong(1_000_000);
    private static final int THREADS = 32;
    private static final int ROUNDS = 50;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private RefreshSessionStore store;

    private long newUserId() {
        return USER_IDS.incrementAndGet();
    }

    private String sessionKey(RefreshToken token) {
        return "auth:session:" + token.sessionId();
    }

    private RefreshSessionStore storeWith(Duration idle, Duration absolute, Duration grace) {
        return new RefreshSessionStore(redisTemplate, idle, absolute, grace);
    }

    private <T> List<T> runConcurrently(ExecutorService executor, List<Callable<T>> tasks) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        List<Future<T>> futures = new ArrayList<>();
        for (Callable<T> task : tasks) {
            futures.add(executor.submit(() -> {
                start.await();
                return task.call();
            }));
        }
        start.countDown();

        List<T> results = new ArrayList<>();
        for (Future<T> future : futures) {
            results.add(future.get(10, TimeUnit.SECONDS));
        }
        return results;
    }

    @Nested
    @DisplayName("회전")
    class Rotate {

        @Test
        @DisplayName("현재 토큰을 제출하면 같은 세션의 새 토큰으로 회전한다")
        void rotatesCurrentToken() {
            // given
            long userId = newUserId();
            RefreshToken token = store.create(userId);

            // when
            RefreshRotation rotation = store.rotate(token);

            // then
            assertThat(rotation.status()).isEqualTo(RefreshRotationStatus.ROTATED);
            assertThat(rotation.userId()).isEqualTo(userId);
            assertThat(rotation.token().sessionId()).isEqualTo(token.sessionId());
        }

        @Test
        @DisplayName("저장소에는 토큰 원문이 아니라 해시만 남는다")
        void storesOnlyHash() {
            // given
            RefreshToken token = store.create(newUserId());
            String secret = token.value().substring(token.sessionId().length() + 1);

            // when
            List<Object> stored = redisTemplate.opsForHash().values(sessionKey(token));

            // then
            assertThat(stored).contains(token.hash()).doesNotContain(secret, token.value());
        }

        @Test
        @DisplayName("같은 토큰으로 동시에 요청하면 매번 한 요청만 회전하고 나머지는 유예 응답을 받는다")
        void onlyOneConcurrentRequestRotates() throws Exception {
            // given
            ExecutorService executor = Executors.newFixedThreadPool(THREADS);
            try {
                for (int round = 0; round < ROUNDS; round++) {
                    RefreshToken token = store.create(newUserId());
                    List<Callable<RefreshRotationStatus>> tasks = new ArrayList<>();
                    for (int i = 0; i < THREADS; i++) {
                        tasks.add(() -> store.rotate(token).status());
                    }

                    // when
                    List<RefreshRotationStatus> statuses = runConcurrently(executor, tasks);

                    // then
                    assertThat(statuses).filteredOn(RefreshRotationStatus.ROTATED::equals).hasSize(1);
                    assertThat(statuses).filteredOn(RefreshRotationStatus.GRACE::equals).hasSize(THREADS - 1);
                }
            } finally {
                executor.shutdownNow();
            }
        }
    }

    @Nested
    @DisplayName("재사용 탐지")
    class ReuseDetection {

        @Test
        @DisplayName("유예 시간 안의 직전 토큰은 새 토큰 없이 유예 응답을 받고 세션은 유지된다")
        void previousTokenWithinGraceKeepsSession() {
            // given
            RefreshToken first = store.create(newUserId());
            RefreshToken second = store.rotate(first).token();

            // when
            RefreshRotation replay = store.rotate(first);

            // then
            assertThat(replay.status()).isEqualTo(RefreshRotationStatus.GRACE);
            assertThat(replay.token()).isNull();
            assertThat(store.rotate(second).status()).isEqualTo(RefreshRotationStatus.ROTATED);
        }

        @Test
        @DisplayName("유예 시간이 지난 직전 토큰을 제출하면 세션을 삭제하고 현재 토큰도 거부한다")
        void previousTokenAfterGraceRevokesSession() {
            // given
            RefreshSessionStore noGrace = storeWith(Duration.ofMinutes(1), Duration.ofMinutes(2), Duration.ZERO);
            RefreshToken first = noGrace.create(newUserId());
            RefreshToken second = noGrace.rotate(first).token();

            // when
            RefreshRotation replay = noGrace.rotate(first);

            // then
            assertThat(replay.status()).isEqualTo(RefreshRotationStatus.REUSE_DETECTED);
            assertThat(noGrace.rotate(second).status()).isEqualTo(RefreshRotationStatus.NOT_FOUND);
        }

        @Test
        @DisplayName("두 번 이상 지난 과거 토큰을 제출해도 세션을 삭제한다")
        void olderTokenRevokesSession() {
            // given
            RefreshToken first = store.create(newUserId());
            RefreshToken second = store.rotate(first).token();
            RefreshToken third = store.rotate(second).token();

            // when
            RefreshRotation replay = store.rotate(first);

            // then
            assertThat(replay.status()).isEqualTo(RefreshRotationStatus.REUSE_DETECTED);
            assertThat(store.rotate(third).status()).isEqualTo(RefreshRotationStatus.NOT_FOUND);
        }

        @Test
        @DisplayName("한 기기에서 재사용이 탐지되어도 같은 사용자의 다른 기기 세션은 유지된다")
        void reuseKeepsOtherDevice() {
            // given
            long userId = newUserId();
            RefreshToken deviceA = store.create(userId);
            RefreshToken deviceB = store.create(userId);
            RefreshToken rotatedA = store.rotate(deviceA).token();
            store.rotate(rotatedA);

            // when
            store.rotate(deviceA);

            // then
            assertThat(store.rotate(deviceB).status()).isEqualTo(RefreshRotationStatus.ROTATED);
        }
    }

    @Nested
    @DisplayName("폐기")
    class Revoke {

        @Test
        @DisplayName("한 기기를 폐기하면 그 기기만 거부되고 다른 기기는 유지된다")
        void revokesOnlyOneDevice() {
            // given
            long userId = newUserId();
            RefreshToken deviceA = store.create(userId);
            RefreshToken deviceB = store.create(userId);

            // when
            store.revoke(deviceA);

            // then
            assertThat(store.rotate(deviceA).status()).isEqualTo(RefreshRotationStatus.NOT_FOUND);
            assertThat(store.rotate(deviceB).status()).isEqualTo(RefreshRotationStatus.ROTATED);
        }

        @Test
        @DisplayName("전체 폐기는 그 사용자의 모든 기기만 삭제한다")
        void revokesAllDevicesOfUser() {
            // given
            long userId = newUserId();
            RefreshToken deviceA = store.create(userId);
            RefreshToken deviceB = store.create(userId);
            RefreshToken otherUser = store.create(newUserId());

            // when
            long revoked = store.revokeAll(userId);

            // then
            assertThat(revoked).isEqualTo(2);
            assertThat(store.rotate(deviceA).status()).isEqualTo(RefreshRotationStatus.NOT_FOUND);
            assertThat(store.rotate(deviceB).status()).isEqualTo(RefreshRotationStatus.NOT_FOUND);
            assertThat(store.rotate(otherUser).status()).isEqualTo(RefreshRotationStatus.ROTATED);
        }

        @Test
        @DisplayName("회전과 폐기가 동시에 일어나도 폐기된 세션은 되살아나지 않는다")
        void concurrentRotateAndRevokeLeavesNoSession() throws Exception {
            // given
            ExecutorService executor = Executors.newFixedThreadPool(2);
            try {
                for (int round = 0; round < ROUNDS; round++) {
                    RefreshToken token = store.create(newUserId());
                    List<Callable<Boolean>> tasks = List.of(
                            () -> {
                                store.rotate(token);
                                return true;
                            },
                            () -> {
                                store.revoke(token);
                                return true;
                            }
                    );

                    // when
                    runConcurrently(executor, tasks);

                    // then
                    assertThat(redisTemplate.hasKey(sessionKey(token))).isFalse();
                }
            } finally {
                executor.shutdownNow();
            }
        }
    }

    @Nested
    @DisplayName("만료")
    class Expiry {

        @Test
        @DisplayName("회전하면 유휴 TTL이 다시 늘어난다")
        void rotationExtendsIdleTtl() {
            // given
            RefreshSessionStore shortIdle = storeWith(Duration.ofMinutes(10), Duration.ofDays(1), Duration.ofSeconds(10));
            RefreshToken token = shortIdle.create(newUserId());
            redisTemplate.expire(sessionKey(token), Duration.ofMinutes(1));

            // when
            shortIdle.rotate(token);

            // then
            assertThat(redisTemplate.getExpire(sessionKey(token), TimeUnit.SECONDS)).isGreaterThan(300);
        }

        @Test
        @DisplayName("회전해도 TTL이 절대 만료 시각을 넘지 않는다")
        void rotationNeverExceedsAbsoluteExpiry() {
            // given
            RefreshSessionStore capped = storeWith(Duration.ofDays(14), Duration.ofSeconds(30), Duration.ofSeconds(10));
            RefreshToken token = capped.create(newUserId());

            // when
            capped.rotate(token);

            // then
            assertThat(redisTemplate.getExpire(sessionKey(token), TimeUnit.MILLISECONDS)).isBetween(1L, 30_000L);
        }

        @Test
        @DisplayName("TTL이 지나면 세션이 사라져 토큰이 거부된다")
        void expiredSessionIsRejected() throws Exception {
            // given
            RefreshSessionStore shortLived = storeWith(Duration.ofMillis(200), Duration.ofSeconds(1), Duration.ZERO);
            RefreshToken token = shortLived.create(newUserId());

            // when
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
            while (Boolean.TRUE.equals(redisTemplate.hasKey(sessionKey(token))) && System.nanoTime() < deadline) {
                TimeUnit.MILLISECONDS.sleep(20);
            }

            // then
            assertThat(shortLived.rotate(token).status()).isEqualTo(RefreshRotationStatus.NOT_FOUND);
        }

        @Test
        @DisplayName("생성, 회전, 폐기 뒤에 만료 시간이 없는 인증 키가 남지 않는다")
        void noAuthKeyWithoutTtl() {
            // given
            long userId = newUserId();
            RefreshToken deviceA = store.create(userId);
            RefreshToken deviceB = store.create(userId);

            // when
            store.rotate(deviceA);
            store.revoke(deviceB);

            // then
            List<String> keysWithoutTtl = new ArrayList<>();
            try (Cursor<String> cursor = redisTemplate.scan(ScanOptions.scanOptions().match("auth:*").count(500).build())) {
                while (cursor.hasNext()) {
                    String key = cursor.next();
                    Long ttl = redisTemplate.getExpire(key);
                    if (ttl != null && ttl == -1) {
                        keysWithoutTtl.add(key);
                    }
                }
            }
            assertThat(keysWithoutTtl).isEmpty();
        }
    }

    @Nested
    @DisplayName("사용자 조회")
    class FindUser {

        @Test
        @DisplayName("세션의 사용자 ID를 돌려주고 토큰을 회전하지 않는다")
        void returnsUserIdWithoutRotating() {
            // given
            long userId = newUserId();
            RefreshToken token = store.create(userId);

            // when
            var found = store.findUserId(token);

            // then
            assertThat(found).contains(userId);
            assertThat(store.rotate(token).status()).isEqualTo(RefreshRotationStatus.ROTATED);
        }

        @Test
        @DisplayName("세션이 없으면 빈 값을 돌려준다")
        void emptyForUnknownSession() {
            // when & then
            assertThat(store.findUserId(RefreshToken.generate())).isEmpty();
        }
    }
}
