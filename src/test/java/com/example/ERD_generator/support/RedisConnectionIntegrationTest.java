package com.example.ERD_generator.support;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Redis 연결")
class RedisConnectionIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Test
    @DisplayName("설정된 비밀번호로 접속해 만료 시간이 있는 값을 저장하고 읽는다")
    void storesAndReadsValueWithTtl() {
        // given
        String key = "auth:test:connection";

        // when
        redisTemplate.opsForValue().set(key, "ok", Duration.ofMinutes(1));

        // then
        assertThat(redisTemplate.opsForValue().get(key)).isEqualTo("ok");
        assertThat(redisTemplate.getExpire(key)).isPositive();
    }
}
