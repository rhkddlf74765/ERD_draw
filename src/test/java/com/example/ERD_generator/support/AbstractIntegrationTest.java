package com.example.ERD_generator.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@IntegrationTest
public class AbstractIntegrationTest {

    private static final int REDIS_PORT = 6379;
    private static final String REDIS_PASSWORD = "test-only-redis-password";

    // static으로 선언하여 전체 테스트 세션 동안 공유
    static final PostgreSQLContainer postgres;
    static final GenericContainer<?> redis;

    static {
        // 운영 compose(deploy/compose.yaml)와 같은 버전을 쓴다
        postgres = new PostgreSQLContainer("postgres:18")
                .withDatabaseName("test_db")
                .withUsername("test_user")
                .withPassword("test_pass")
                .withReuse(true); // 컨테이너 재사용 옵션 (로컬 환경 도움)

        redis = new GenericContainer<>("redis:8.2-alpine")
                .withExposedPorts(REDIS_PORT)
                // 운영 compose와 같은 권한으로 실행해 스크립트가 ACL에 막히면 테스트에서 드러나게 한다
                .withCommand("redis-server",
                        "--user", "default", "on", ">" + REDIS_PASSWORD, "~auth:*", "&*", "+@all", "-@dangerous",
                        "--maxmemory-policy", "noeviction");

        postgres.start(); // 컨테이너 즉시 시작
        redis.start();
    }

    /**
     * 테스트 컨테이너의 접속 정보를 Spring 설정으로 넘긴다.
     *
     * @param registry 테스트 실행 시점에 값을 등록하는 레지스트리
     */
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        // Hibernate가 테이블을 자동으로 생성하도록 강제 (필요시)
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(REDIS_PORT));
        registry.add("spring.data.redis.password", () -> REDIS_PASSWORD);
    }
}
