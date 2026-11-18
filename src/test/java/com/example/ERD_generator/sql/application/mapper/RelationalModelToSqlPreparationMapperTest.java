package com.example.ERD_generator.sql.application.mapper;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.relationalModel.snapshot.ColumnSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.ColumnTypeSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.RelationalModelSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.RelationalTypeFamily;
import com.example.ERD_generator.relationalModel.snapshot.TableSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.DefaultValueConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.DefaultValueTypeSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.ForeignKeyConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.NotNullConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.PrimaryKeyConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.TableConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.UniqueConstraintSnapshot;
import com.example.ERD_generator.sql.application.mapper.constraint.ForeignKeyPreparationMapper;
import com.example.ERD_generator.sql.application.mapper.constraint.PrimaryKeyPreparationMapper;
import com.example.ERD_generator.sql.application.mapper.constraint.UniquePreparationMapper;
import com.example.ERD_generator.sql.domain.preparation.DefaultValueType;
import com.example.ERD_generator.sql.domain.preparation.DeferrableOption;
import com.example.ERD_generator.sql.domain.preparation.ForeignKeyMatchType;
import com.example.ERD_generator.sql.domain.preparation.GenerationStrategy;
import com.example.ERD_generator.sql.domain.preparation.ReferentialAction;
import com.example.ERD_generator.sql.domain.preparation.SqlPreparationContext;
import com.example.ERD_generator.sql.domain.preparation.TypeFamily;
import com.example.ERD_generator.sql.domain.preparation.constraint.ForeignKeyConstraint;
import com.example.ERD_generator.sql.domain.preparation.constraint.PrimaryKeyConstraint;
import com.example.ERD_generator.sql.domain.preparation.constraint.TableConstraint;
import com.example.ERD_generator.sql.domain.preparation.constraint.UniqueConstraint;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@UnitTest
@DisplayName("관계형 모델 스냅샷의 SQL 준비 데이터 변환")
class RelationalModelToSqlPreparationMapperTest {

    private final RelationalModelToSqlPreparationMapper mapper =
            new RelationalModelToSqlPreparationMapper(
                    List.of(
                            new PrimaryKeyPreparationMapper(),
                            new UniquePreparationMapper(),
                            new ForeignKeyPreparationMapper()
                    )
            );

    @Test
    @DisplayName("여러 Table Snapshot을 SqlPreparationContext로 변환한다")
    void mapMultipleTables() {
        RelationalModelSnapshot snapshot =
                snapshot(
                        table(
                                "users",
                                List.of(column("id", RelationalTypeFamily.BIGINT)),
                                List.of()
                        ),
                        table(
                                "workspace",
                                List.of(column("id", RelationalTypeFamily.BIGINT)),
                                List.of()
                        )
                );

        SqlPreparationContext context =
                mapper.toContext(snapshot);

        assertEquals(2, context.tables().size());
        assertEquals("users", context.tables().get(0).name());
        assertEquals("workspace", context.tables().get(1).name());
    }

    @Test
    @DisplayName("Table Snapshot을 SqlPreparation Table로 변환한다")
    void mapTable() {
        RelationalModelSnapshot snapshot =
                snapshot(
                        table(
                                "users",
                                List.of(
                                        column(
                                                "id",
                                                RelationalTypeFamily.BIGINT
                                        )
                                ),
                                List.of()
                        )
                );

        SqlPreparationContext.Table table =
                mapper.toContext(snapshot)
                        .tables()
                        .get(0);

        assertEquals("users", table.name());
        assertEquals(1, table.columns().size());
        assertTrue(table.constraints().isEmpty());
    }

    @Test
    @DisplayName("Column Snapshot의 이름과 타입을 변환한다")
    void mapColumn() {
        SqlPreparationContext.Column column =
                mapSingleColumn(
                        column(
                                "id",
                                RelationalTypeFamily.BIGINT
                        )
                );

        assertEquals("id", column.name());
        assertEquals(
                TypeFamily.BIGINT,
                column.type().family()
        );

        assertNull(column.type().length());
        assertNull(column.type().precision());
        assertNull(column.type().scale());
    }

    @Test
    @DisplayName("NOT NULL Constraint를 nullable false로 변환한다")
    void mapNotNullConstraint() {
        ColumnSnapshot columnSnapshot =
                new ColumnSnapshot(
                        "email",
                        type(RelationalTypeFamily.VARCHAR),
                        List.of(
                                new NotNullConstraintSnapshot()
                        )
                );

        SqlPreparationContext.Column result =
                mapSingleColumn(columnSnapshot);

        assertFalse(result.nullable());
    }

    @Test
    @DisplayName("NOT NULL이 없는 Column을 nullable true로 변환한다")
    void mapNullableColumn() {
        SqlPreparationContext.Column result =
                mapSingleColumn(
                        column(
                                "email",
                                RelationalTypeFamily.VARCHAR
                        )
                );

        assertTrue(result.nullable());
    }

    @Test
    @DisplayName("DEFAULT Constraint를 DefaultValue로 변환한다")
    void mapDefaultValue() {
        ColumnSnapshot columnSnapshot =
                new ColumnSnapshot(
                        "retry_count",
                        type(RelationalTypeFamily.INTEGER),
                        List.of(
                                new DefaultValueConstraintSnapshot(
                                        DefaultValueTypeSnapshot.NUMBER,
                                        "10"
                                )
                        )
                );

        SqlPreparationContext.Column result =
                mapSingleColumn(columnSnapshot);

        assertNotNull(result.defaultValue());

        assertEquals(
                DefaultValueType.NUMBER,
                result.defaultValue().type()
        );

        assertEquals(
                "10",
                result.defaultValue().value()
        );
    }

    @Test
    @DisplayName("Snapshot에 Generation Strategy가 없으면 NONE으로 변환한다")
    void generationStrategyShouldBeNone() {
        SqlPreparationContext.Column result =
                mapSingleColumn(
                        column(
                                "id",
                                RelationalTypeFamily.BIGINT
                        )
                );

        assertEquals(
                GenerationStrategy.NONE,
                result.generationStrategy()
        );
    }

    @Test
    @DisplayName("Primary Key Constraint를 변환한다")
    void mapPrimaryKey() {
        TableSnapshot table =
                table(
                        "users",
                        List.of(
                                column(
                                        "id",
                                        RelationalTypeFamily.BIGINT
                                )
                        ),
                        List.of(
                                new PrimaryKeyConstraintSnapshot(
                                        List.of("id")
                                )
                        )
                );

        PrimaryKeyConstraint result =
                findConstraint(
                        mapSingleTable(table),
                        PrimaryKeyConstraint.class
                );

        assertEquals(
                List.of("id"),
                result.columns()
        );
    }

    @Test
    @DisplayName("Composite Primary Key 순서를 유지한다")
    void mapCompositePrimaryKey() {
        TableSnapshot table =
                table(
                        "membership",
                        List.of(
                                column(
                                        "workspace_id",
                                        RelationalTypeFamily.BIGINT
                                ),
                                column(
                                        "user_id",
                                        RelationalTypeFamily.BIGINT
                                )
                        ),
                        List.of(
                                new PrimaryKeyConstraintSnapshot(
                                        List.of(
                                                "workspace_id",
                                                "user_id"
                                        )
                                )
                        )
                );

        PrimaryKeyConstraint result =
                findConstraint(
                        mapSingleTable(table),
                        PrimaryKeyConstraint.class
                );

        assertEquals(
                List.of(
                        "workspace_id",
                        "user_id"
                ),
                result.columns()
        );
    }

    @Test
    @DisplayName("UNIQUE Constraint를 변환한다")
    void mapUniqueConstraint() {
        TableSnapshot table =
                table(
                        "users",
                        List.of(
                                column(
                                        "email",
                                        RelationalTypeFamily.VARCHAR
                                )
                        ),
                        List.of(
                                new UniqueConstraintSnapshot(
                                        List.of("email")
                                )
                        )
                );

        UniqueConstraint result =
                findConstraint(
                        mapSingleTable(table),
                        UniqueConstraint.class
                );

        assertEquals(
                List.of("email"),
                result.columns()
        );
    }

    @Test
    @DisplayName("Composite UNIQUE 순서를 유지한다")
    void mapCompositeUniqueConstraint() {
        TableSnapshot table =
                table(
                        "membership",
                        List.of(
                                column(
                                        "workspace_id",
                                        RelationalTypeFamily.BIGINT
                                ),
                                column(
                                        "user_id",
                                        RelationalTypeFamily.BIGINT
                                )
                        ),
                        List.of(
                                new UniqueConstraintSnapshot(
                                        List.of(
                                                "workspace_id",
                                                "user_id"
                                        )
                                )
                        )
                );

        UniqueConstraint result =
                findConstraint(
                        mapSingleTable(table),
                        UniqueConstraint.class
                );

        assertEquals(
                List.of(
                        "workspace_id",
                        "user_id"
                ),
                result.columns()
        );
    }

    @Test
    @DisplayName("Foreign Key Constraint를 변환한다")
    void mapForeignKey() {
        TableSnapshot table =
                table(
                        "users",
                        List.of(
                                column(
                                        "workspace_id",
                                        RelationalTypeFamily.BIGINT
                                )
                        ),
                        List.of(
                                new ForeignKeyConstraintSnapshot(
                                        List.of("workspace_id"),
                                        "workspace",
                                        List.of("id")
                                )
                        )
                );

        ForeignKeyConstraint result =
                findConstraint(
                        mapSingleTable(table),
                        ForeignKeyConstraint.class
                );

        assertEquals(
                List.of("workspace_id"),
                result.localColumns()
        );

        assertEquals(
                "workspace",
                result.referencedTable()
        );

        assertEquals(
                List.of("id"),
                result.referencedColumns()
        );
    }

    @Test
    @DisplayName("Composite Foreign Key의 local referenced Column 순서를 유지한다")
    void mapCompositeForeignKey() {
        TableSnapshot table =
                table(
                        "relation",
                        List.of(
                                column(
                                        "workspace_id",
                                        RelationalTypeFamily.BIGINT
                                ),
                                column(
                                        "entity_id",
                                        RelationalTypeFamily.BIGINT
                                )
                        ),
                        List.of(
                                new ForeignKeyConstraintSnapshot(
                                        List.of(
                                                "workspace_id",
                                                "entity_id"
                                        ),
                                        "entity",
                                        List.of(
                                                "workspace_id",
                                                "entity_id"
                                        )
                                )
                        )
                );

        ForeignKeyConstraint result =
                findConstraint(
                        mapSingleTable(table),
                        ForeignKeyConstraint.class
                );

        assertEquals(
                List.of(
                        "workspace_id",
                        "entity_id"
                ),
                result.localColumns()
        );

        assertEquals(
                List.of(
                        "workspace_id",
                        "entity_id"
                ),
                result.referencedColumns()
        );
    }

    @Test
    @DisplayName("Foreign Key의 정의되지 않은 SQL 옵션은 UNSPECIFIED로 변환한다")
    void mapForeignKeyOptionsAsUnspecified() {
        TableSnapshot table =
                table(
                        "users",
                        List.of(
                                column(
                                        "workspace_id",
                                        RelationalTypeFamily.BIGINT
                                )
                        ),
                        List.of(
                                new ForeignKeyConstraintSnapshot(
                                        List.of("workspace_id"),
                                        "workspace",
                                        List.of("id")
                                )
                        )
                );

        ForeignKeyConstraint result =
                findConstraint(
                        mapSingleTable(table),
                        ForeignKeyConstraint.class
                );

        assertEquals(
                ReferentialAction.UNSPECIFIED,
                result.onDelete()
        );

        assertEquals(
                ReferentialAction.UNSPECIFIED,
                result.onUpdate()
        );

        assertEquals(
                ForeignKeyMatchType.UNSPECIFIED,
                result.matchType()
        );

        assertEquals(
                DeferrableOption.UNSPECIFIED,
                result.deferrable()
        );
    }

    @Test
    @DisplayName("하나의 Column이 PK와 FK에 동시에 참여할 수 있다")
    void mapColumnParticipatingInPrimaryKeyAndForeignKey() {
        TableSnapshot table =
                table(
                        "workspace_user",
                        List.of(
                                column(
                                        "workspace_id",
                                        RelationalTypeFamily.BIGINT
                                )
                        ),
                        List.of(
                                new PrimaryKeyConstraintSnapshot(
                                        List.of("workspace_id")
                                ),
                                new ForeignKeyConstraintSnapshot(
                                        List.of("workspace_id"),
                                        "workspace",
                                        List.of("id")
                                )
                        )
                );

        SqlPreparationContext.Table result =
                mapSingleTable(table);

        assertEquals(
                2,
                result.constraints().size()
        );

        findConstraint(
                result,
                PrimaryKeyConstraint.class
        );

        findConstraint(
                result,
                ForeignKeyConstraint.class
        );
    }

    @Test
    @DisplayName("하나의 Column이 UNIQUE와 FK에 동시에 참여할 수 있다")
    void mapColumnParticipatingInUniqueAndForeignKey() {
        TableSnapshot table =
                table(
                        "users",
                        List.of(
                                column(
                                        "workspace_id",
                                        RelationalTypeFamily.BIGINT
                                )
                        ),
                        List.of(
                                new UniqueConstraintSnapshot(
                                        List.of("workspace_id")
                                ),
                                new ForeignKeyConstraintSnapshot(
                                        List.of("workspace_id"),
                                        "workspace",
                                        List.of("id")
                                )
                        )
                );

        SqlPreparationContext.Table result =
                mapSingleTable(table);

        assertEquals(
                2,
                result.constraints().size()
        );

        findConstraint(
                result,
                UniqueConstraint.class
        );

        findConstraint(
                result,
                ForeignKeyConstraint.class
        );
    }

    @Test
    @DisplayName("복수 Table과 복합 Constraint가 포함된 Snapshot 전체를 변환한다")
    void mapComplexSnapshot() {
        TableSnapshot workspace =
                table(
                        "workspace",
                        List.of(
                                new ColumnSnapshot(
                                        "id",
                                        type(
                                                RelationalTypeFamily.BIGINT
                                        ),
                                        List.of(
                                                new NotNullConstraintSnapshot()
                                        )
                                )
                        ),
                        List.of(
                                new PrimaryKeyConstraintSnapshot(
                                        List.of("id")
                                )
                        )
                );

        TableSnapshot entity =
                table(
                        "entity",
                        List.of(
                                column(
                                        "workspace_id",
                                        RelationalTypeFamily.BIGINT
                                ),
                                column(
                                        "entity_id",
                                        RelationalTypeFamily.BIGINT
                                ),
                                new ColumnSnapshot(
                                        "name",
                                        type(
                                                RelationalTypeFamily.VARCHAR
                                        ),
                                        List.of(
                                                new NotNullConstraintSnapshot(),
                                                new DefaultValueConstraintSnapshot(
                                                        DefaultValueTypeSnapshot.STRING,
                                                        "unknown"
                                                )
                                        )
                                )
                        ),
                        List.of(
                                new PrimaryKeyConstraintSnapshot(
                                        List.of(
                                                "workspace_id",
                                                "entity_id"
                                        )
                                ),
                                new UniqueConstraintSnapshot(
                                        List.of(
                                                "workspace_id",
                                                "name"
                                        )
                                ),
                                new ForeignKeyConstraintSnapshot(
                                        List.of("workspace_id"),
                                        "workspace",
                                        List.of("id")
                                )
                        )
                );

        SqlPreparationContext context =
                mapper.toContext(
                        snapshot(
                                workspace,
                                entity
                        )
                );

        assertEquals(
                2,
                context.tables().size()
        );

        SqlPreparationContext.Table entityResult =
                context.tables().get(1);

        assertEquals(
                3,
                entityResult.columns().size()
        );

        assertEquals(
                3,
                entityResult.constraints().size()
        );

        assertFalse(
                entityResult.columns()
                        .get(2)
                        .nullable()
        );

        assertEquals(
                "unknown",
                entityResult.columns()
                        .get(2)
                        .defaultValue()
                        .value()
        );

        PrimaryKeyConstraint primaryKey =
                findConstraint(
                        entityResult,
                        PrimaryKeyConstraint.class
                );

        assertEquals(
                List.of(
                        "workspace_id",
                        "entity_id"
                ),
                primaryKey.columns()
        );
    }

    @Test
    @DisplayName("DATETIME Snapshot은 SQL TIMESTAMP로 변환한다")
    void mapDateTimeAsTimestamp() {
        SqlPreparationContext.Column result =
                mapSingleColumn(
                        column(
                                "created_at",
                                RelationalTypeFamily.DATETIME
                        )
                );

        assertEquals(
                TypeFamily.TIMESTAMP,
                result.type().family()
        );
    }

    @Test
    @DisplayName("SQL Preparation이 TIME을 지원하지 않으면 변환에 실패한다")
    void failWhenTimeTypeIsUnsupported() {
        RelationalModelSnapshot snapshot =
                snapshot(
                        table(
                                "schedule",
                                List.of(
                                        column(
                                                "start_time",
                                                RelationalTypeFamily.TIME
                                        )
                                ),
                                List.of()
                        )
                );

        assertThrows(
                UnsupportedOperationException.class,
                () -> mapper.toContext(snapshot)
        );
    }

    @Test
    @DisplayName("SQL Preparation이 TIMEZONE을 지원하지 않으면 변환에 실패한다")
    void failWhenTimezoneTypeIsUnsupported() {
        RelationalModelSnapshot snapshot =
                snapshot(
                        table(
                                "event",
                                List.of(
                                        column(
                                                "timezone",
                                                RelationalTypeFamily.TIMEZONE
                                        )
                                ),
                                List.of()
                        )
                );

        assertThrows(
                UnsupportedOperationException.class,
                () -> mapper.toContext(snapshot)
        );
    }

    /*
     * =========================================================
     * Fixture
     * =========================================================
     */

    private RelationalModelSnapshot snapshot(
            TableSnapshot... tables
    ) {
        return new RelationalModelSnapshot(
                List.of(tables)
        );
    }

    private TableSnapshot table(
            String name,
            List<ColumnSnapshot> columns,
            List<TableConstraintSnapshot> constraints
    ) {
        return new TableSnapshot(
                name,
                columns,
                constraints
        );
    }

    private ColumnSnapshot column(
            String name,
            RelationalTypeFamily family
    ) {
        return new ColumnSnapshot(
                name,
                type(family),
                List.of()
        );
    }

    private ColumnTypeSnapshot type(
            RelationalTypeFamily family
    ) {
        return new ColumnTypeSnapshot(
                family,
                null,
                null,
                null
        );
    }

    private SqlPreparationContext.Table mapSingleTable(
            TableSnapshot table
    ) {
        return mapper.toContext(
                        snapshot(table)
                )
                .tables()
                .get(0);
    }

    private SqlPreparationContext.Column mapSingleColumn(
            ColumnSnapshot column
    ) {
        return mapSingleTable(
                table(
                        "test_table",
                        List.of(column),
                        List.of()
                )
        )
                .columns()
                .get(0);
    }

    private <T extends TableConstraint> T findConstraint(
            SqlPreparationContext.Table table,
            Class<T> type
    ) {
        return table.constraints()
                .stream()
                .filter(type::isInstance)
                .map(type::cast)
                .findFirst()
                .orElseThrow(
                        () -> new AssertionError(
                                "Constraint를 찾을 수 없습니다: "
                                        + type.getSimpleName()
                        )
                );
    }
}