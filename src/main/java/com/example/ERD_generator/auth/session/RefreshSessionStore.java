package com.example.ERD_generator.auth.session;

import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

/**
 * 기기별 Refresh 세션을 Redis에 저장한다.
 * 상태를 읽고 바꾸는 작업은 모두 Lua 스크립트로 실행해 동시 요청에서도 원자성을 보장하고,
 * 만료는 Redis TTL에 맡겨 별도의 정리 작업을 두지 않는다.
 */
@Component
@SuppressWarnings("rawtypes")
public class RefreshSessionStore {

    private static final String SESSION_KEY_PREFIX = "auth:session:";
    private static final String USER_KEY_PREFIX = "auth:user:";
    private static final String USER_KEY_SUFFIX = ":sessions";

    private static final RedisScript<Long> CREATE_SCRIPT = script("refresh-session-create", Long.class);
    private static final RedisScript<List> ROTATE_SCRIPT = script("refresh-session-rotate", List.class);
    private static final RedisScript<Long> REVOKE_SCRIPT = script("refresh-session-revoke", Long.class);
    private static final RedisScript<Long> REVOKE_ALL_SCRIPT = script("refresh-session-revoke-all", Long.class);

    private final StringRedisTemplate redisTemplate;
    private final Duration idleTtl;
    private final Duration absoluteTtl;
    private final Duration gracePeriod;

    /**
     * 세션 수명 정책으로 저장소를 만든다.
     *
     * @param redisTemplate Redis 접근 템플릿
     * @param idleTtl       재발급이 없을 때 세션이 유지되는 시간
     * @param absoluteTtl   재발급과 관계없이 세션이 유지되는 최대 시간
     * @param gracePeriod   회전 직후 직전 토큰을 탈취로 보지 않는 시간
     */
    public RefreshSessionStore(
            StringRedisTemplate redisTemplate,
            @Value("${app.auth.refresh.idle-ttl:14d}") Duration idleTtl,
            @Value("${app.auth.refresh.absolute-ttl:30d}") Duration absoluteTtl,
            @Value("${app.auth.refresh.grace-period:10s}") Duration gracePeriod
    ) {
        this.redisTemplate = redisTemplate;
        this.idleTtl = idleTtl;
        this.absoluteTtl = absoluteTtl;
        this.gracePeriod = gracePeriod;
    }

    /**
     * 새 기기 세션을 만들고 그 세션의 첫 토큰을 돌려준다.
     *
     * @param userId 사용자 ID
     * @return 쿠키로 내려보낼 Refresh 토큰
     */
    public RefreshToken create(Long userId) {
        RefreshToken token = RefreshToken.generate();
        redisTemplate.execute(
                CREATE_SCRIPT,
                List.of(sessionKey(token.sessionId()), userKey(userId)),
                token.sessionId(),
                userId.toString(),
                token.hash(),
                String.valueOf(idleTtl.toMillis()),
                String.valueOf(absoluteTtl.toMillis())
        );
        return token;
    }

    /**
     * 제출된 토큰을 판정하고, 현재 토큰이면 새 토큰으로 회전한다.
     * 과거 토큰이면 탈취로 보고 그 기기의 세션만 삭제한다.
     *
     * @param presented 제출된 토큰
     * @return 판정 결과와, 회전했다면 새 토큰
     */
    @SuppressWarnings("unchecked")
    public RefreshRotation rotate(RefreshToken presented) {
        RefreshToken next = presented.next();
        List<String> result = redisTemplate.execute(
                ROTATE_SCRIPT,
                List.of(sessionKey(presented.sessionId())),
                presented.sessionId(),
                presented.hash(),
                next.hash(),
                String.valueOf(idleTtl.toMillis()),
                String.valueOf(gracePeriod.toMillis())
        );

        RefreshRotationStatus status = RefreshRotationStatus.valueOf(result.get(0));
        Long userId = parseUserId(result.get(1));
        if (status == RefreshRotationStatus.ROTATED) {
            return new RefreshRotation(status, userId, next);
        }
        return new RefreshRotation(status, userId, null);
    }

    /**
     * 토큰이 속한 기기의 세션만 삭제한다. 다른 기기의 세션은 유지된다.
     *
     * @param token 폐기할 세션의 토큰
     */
    public void revoke(RefreshToken token) {
        redisTemplate.execute(
                REVOKE_SCRIPT,
                List.of(sessionKey(token.sessionId())),
                token.sessionId()
        );
    }

    /**
     * 사용자의 모든 기기 세션을 삭제한다.
     *
     * @param userId 사용자 ID
     * @return 삭제한 세션 수
     */
    public long revokeAll(Long userId) {
        return redisTemplate.execute(REVOKE_ALL_SCRIPT, List.of(userKey(userId)));
    }

    /**
     * 스크립트가 돌려준 사용자 ID를 숫자로 바꾼다.
     *
     * @param value 사용자 ID 문자열. 세션이 없으면 빈 문자열
     * @return 사용자 ID, 없으면 null
     */
    private Long parseUserId(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        return Long.valueOf(value);
    }

    /**
     * 세션 키를 만든다.
     *
     * @param sessionId 세션 ID
     * @return Redis 키
     */
    private String sessionKey(String sessionId) {
        return SESSION_KEY_PREFIX + sessionId;
    }

    /**
     * 사용자별 세션 목록 키를 만든다.
     *
     * @param userId 사용자 ID
     * @return Redis 키
     */
    private String userKey(Long userId) {
        return USER_KEY_PREFIX + userId + USER_KEY_SUFFIX;
    }

    /**
     * 클래스패스의 Lua 스크립트를 읽는다.
     *
     * @param name       확장자를 뺀 스크립트 이름
     * @param resultType 스크립트 반환 타입
     * @param <T>        반환 타입
     * @return 실행 가능한 스크립트
     */
    private static <T> RedisScript<T> script(String name, Class<T> resultType) {
        return RedisScript.of(new ClassPathResource("redis/" + name + ".lua"), resultType);
    }
}
