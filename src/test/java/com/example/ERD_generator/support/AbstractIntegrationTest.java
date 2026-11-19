package com.example.ERD_generator.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@IntegrationTest
public class AbstractIntegrationTest {

    // static으로 선언하여 전체 테스트 세션 동안 공유
    static final PostgreSQLContainer postgres;

    static {
        // 운영 compose(deploy/compose.yaml)와 같은 버전을 쓴다
        postgres = new PostgreSQLContainer("postgres:18")
                .withDatabaseName("test_db")
                .withUsername("test_user")
                .withPassword("test_pass")
                .withReuse(true); // 컨테이너 재사용 옵션 (로컬 환경 도움)

        postgres.start(); // 컨테이너 즉시 시작
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        // Hibernate가 테이블을 자동으로 생성하도록 강제 (필요시)
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
    }
}
