package com.example.ERD_generator.support;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 빈 DB에 마이그레이션을 적용한 결과를 검증한다.
 * 엔티티와 마이그레이션 스키마가 다르면 Hibernate 검사({@code ddl-auto=validate})에서 컨텍스트가 뜨지 않아 이 테스트부터 실패한다.
 */
@DisplayName("Flyway 마이그레이션")
class FlywayMigrationIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private Flyway flyway;

    @Test
    @DisplayName("빈 DB에 마이그레이션을 적용하면 V1이 성공으로 기록된다")
    void baselineMigrationSucceedsOnEmptyDatabase() {
        // when
        MigrationInfo current = flyway.info().current();

        // then
        assertThat(current.getVersion().getVersion()).isEqualTo("1");
        assertThat(current.getState()).isEqualTo(MigrationState.SUCCESS);
    }
}
