package com.example.ERD_generator.support;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.MigrationState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 빈 DB에 마이그레이션을 적용한 결과를 검증한다.
 * 엔티티와 마이그레이션 스키마가 다르면 Hibernate 검사({@code ddl-auto=validate})에서 컨텍스트가 뜨지 않아 이 테스트부터 실패한다.
 */
@DisplayName("Flyway 마이그레이션")
class FlywayMigrationIntegrationTest extends AbstractIntegrationTest {

    /**
     * 현재 스키마에서 참조하는 쪽 컬럼으로 시작하는 인덱스가 없는 외래 키를 "테이블.컬럼" 형식으로 찾는다.
     * 인덱스의 앞쪽 컬럼이 외래 키 컬럼과 같으면(예: (group_id, position) 유니크 인덱스와 group_id 외래 키) 있는 것으로 본다.
     */
    private static final String FOREIGN_KEYS_WITHOUT_INDEX = """
            select c.conrelid::regclass::text || '.' || string_agg(a.attname, ',' order by k.ord)
            from pg_constraint c
            cross join lateral unnest(c.conkey) with ordinality k(attnum, ord)
            join pg_attribute a on a.attrelid = c.conrelid and a.attnum = k.attnum
            where c.contype = 'f'
              and c.connamespace = current_schema()::regnamespace
              and not exists (
                  select 1 from pg_index i
                  where i.indrelid = c.conrelid
                    and (i.indkey::int2[])[0:cardinality(c.conkey) - 1] = c.conkey
              )
            group by c.oid, c.conrelid
            """;

    /**
     * 현재 스키마에서 workspace_id 열이 있는데 workspaces를 가리키는 외래 키가 없는 테이블을 찾는다.
     */
    private static final String WORKSPACE_TABLES_WITHOUT_FOREIGN_KEY = """
            select col.table_name
            from information_schema.columns col
            where col.table_schema = current_schema()
              and col.column_name = 'workspace_id'
              and not exists (
                  select 1 from pg_constraint c
                  join pg_attribute a on a.attrelid = c.conrelid and a.attnum = any(c.conkey)
                  where c.contype = 'f'
                    and c.conrelid = (current_schema() || '.' || col.table_name)::regclass
                    and c.confrelid = (current_schema() || '.workspaces')::regclass
                    and a.attname = 'workspace_id'
              )
            """;

    @Autowired
    private Flyway flyway;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("빈 DB에 마이그레이션을 적용하면 모두 성공하고 남은 마이그레이션이 없다")
    void allMigrationsSucceedOnEmptyDatabase() {
        // when
        MigrationInfo[] applied = flyway.info().applied();
        MigrationInfo[] pending = flyway.info().pending();

        // then
        assertThat(applied).isNotEmpty();
        assertThat(Arrays.stream(applied).map(MigrationInfo::getState)).containsOnly(MigrationState.SUCCESS);
        assertThat(pending).isEmpty();
    }

    @Test
    @DisplayName("모든 외래 키는 참조하는 쪽 컬럼으로 시작하는 인덱스가 있다")
    void everyForeignKeyHasLeadingIndex() {
        // when
        List<String> withoutIndex = jdbcTemplate.queryForList(FOREIGN_KEYS_WITHOUT_INDEX, String.class);

        // then
        assertThat(withoutIndex)
                .as("부모 행을 지울 때 자식 테이블 전체를 훑게 된다. 새 마이그레이션에 인덱스를 추가한다")
                .isEmpty();
    }

    @Test
    @DisplayName("workspace_id 열이 있는 모든 테이블은 workspaces를 가리키는 외래 키가 있다")
    void everyWorkspaceTableReferencesWorkspaces() {
        // when
        List<String> withoutForeignKey = jdbcTemplate.queryForList(WORKSPACE_TABLES_WITHOUT_FOREIGN_KEY, String.class);

        // then
        assertThat(withoutForeignKey)
                .as("작업 공간을 지워도 이 테이블의 행이 남는다. 새 마이그레이션에 ON DELETE CASCADE 외래 키를 추가한다")
                .isEmpty();
    }
}
