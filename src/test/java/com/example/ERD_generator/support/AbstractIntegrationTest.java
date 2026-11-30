package com.example.ERD_generator.support;

import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@IntegrationTest
@Import(AbstractIntegrationTest.CleanMigrateOnStartup.class)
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
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(REDIS_PORT));
        registry.add("spring.data.redis.password", () -> REDIS_PASSWORD);
    }

    /**
     * 테스트 컨텍스트가 뜰 때마다 스키마를 비우고 마이그레이션을 처음부터 다시 적용한다.
     * 컨테이너는 테스트 세션 전체(로컬에서는 실행 사이에도)에서 공유되므로, 앞 컨텍스트의 데이터가 다음 컨텍스트로 넘어가지 않게 한다.
     * Flyway 도입 전의 {@code ddl-auto=create-drop}이 주던 "컨텍스트마다 빈 스키마"와 같다.
     */
    @TestConfiguration(proxyBeanMethods = false)
    static class CleanMigrateOnStartup {

        /**
         * 기본 전략(migrate만) 대신 clean 후 migrate하는 전략을 등록한다.
         * clean은 테스트 설정({@code spring.flyway.clean-disabled=false})에서만 허용된다.
         *
         * @return clean 후 migrate하는 마이그레이션 전략
         */
        @Bean
        FlywayMigrationStrategy cleanThenMigrate() {
            return flyway -> {
                flyway.clean();
                flyway.migrate();
            };
        }
    }
}
