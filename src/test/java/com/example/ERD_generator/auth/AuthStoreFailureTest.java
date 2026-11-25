package com.example.ERD_generator.auth;

import com.example.ERD_generator.auth.session.RefreshSessionStore;
import com.example.ERD_generator.auth.session.RefreshToken;
import com.example.ERD_generator.support.UnitTest;
import java.time.Duration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 아무것도 열려 있지 않은 포트의 실제 Redis 클라이언트로, 접근 실패가 저장소 장애 예외로 바뀌는지 검증한다.
 * 컨테이너가 필요 없어 단위 테스트로 분류한다.
 */
@UnitTest
@DisplayName("인증 저장소 장애")
class AuthStoreFailureTest {

    private static LettuceConnectionFactory connectionFactory;
    private static RefreshSessionStore sessionStore;
    private static LoginAttemptLimiter limiter;

    /**
     * 닫힌 포트(1번)를 가리키는 Redis 클라이언트를 만든다.
     */
    @BeforeAll
    static void setUp() {
        LettuceClientConfiguration client = LettuceClientConfiguration.builder()
                .commandTimeout(Duration.ofMillis(500))
                .build();
        connectionFactory = new LettuceConnectionFactory(new RedisStandaloneConfiguration("127.0.0.1", 1), client);
        connectionFactory.afterPropertiesSet();
        connectionFactory.start();

        StringRedisTemplate template = new StringRedisTemplate(connectionFactory);
        sessionStore = new RefreshSessionStore(template, Duration.ofDays(14), Duration.ofDays(30), Duration.ofSeconds(10));
        limiter = new LoginAttemptLimiter(template, 10, Duration.ofMinutes(10));
    }

    /**
     * 클라이언트 자원을 정리한다.
     */
    @AfterAll
    static void tearDown() {
        connectionFactory.destroy();
    }

    @Test
    @DisplayName("재발급 회전에 실패하면 토큰 오류가 아닌 저장소 장애로 알린다")
    void rotateFailure() {
        // given
        RefreshToken token = RefreshToken.generate();

        // when & then
        assertThatThrownBy(() -> sessionStore.rotate(token)).isInstanceOf(AuthStoreUnavailableException.class);
    }

    @Test
    @DisplayName("세션의 사용자 조회에 실패하면 저장소 장애로 알린다")
    void findUserIdFailure() {
        // given
        RefreshToken token = RefreshToken.generate();

        // when & then
        assertThatThrownBy(() -> sessionStore.findUserId(token)).isInstanceOf(AuthStoreUnavailableException.class);
    }

    @Test
    @DisplayName("세션 폐기에 실패하면 저장소 장애로 알려 로그아웃 성공으로 처리되지 않게 한다")
    void revokeFailure() {
        // given
        RefreshToken token = RefreshToken.generate();

        // when & then
        assertThatThrownBy(() -> sessionStore.revoke(token)).isInstanceOf(AuthStoreUnavailableException.class);
    }

    @Test
    @DisplayName("로그인 시도 기록에 실패하면 제한을 건너뛰지 않고 저장소 장애로 알린다")
    void limiterFailure() {
        // when & then
        assertThatThrownBy(() -> limiter.recordAttempt("a@example.com"))
                .isInstanceOf(AuthStoreUnavailableException.class);
    }
}
