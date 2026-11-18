package com.example.ERD_generator.sql.domain.preparation;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.sql.domain.preparation.*;
import com.example.ERD_generator.sql.domain.preparation.constraint.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@UnitTest
@DisplayName("SQL 준비 컨텍스트")
class SqlPreparationContextTest {

    /*
     * =========================================================
     * Context / Table
     * =========================================================
     */

    @Test
    @DisplayName("여러 개의 테이블을 가진 PreparationContext를 생성할 수 있다")
    void createContextWithMultipleTables() {
        // given
        SqlPreparationContext.Table users =
                table(
                        "users",
                        List.of(
                                column("id")
                        )
                );

        SqlPreparationContext.Table workspace =
                table(
                        "workspace",
                        List.of(
                                column("id")
                        )
                );

        // when
        SqlPreparationContext context =
                new SqlPreparationContext(
                        List.of(
                                users,
                                workspace
                        )
                );

        // then
        assertEquals(
                2,
                context.tables().size()
        );

        assertEquals(
                "users",
                context.tables().get(0).name()
        );

        assertEquals(
                "workspace",
                context.tables().get(1).name()
        );
    }

    @Test
    @DisplayName("테이블은 여러 개의 컬럼을 가질 수 있다")
    void tableCanHaveMultipleColumns() {
        // when
        SqlPreparationContext.Table table =
                table(
                        "users",
                        List.of(
                                column("id"),
                                column("email"),
                                column("name")
                        )
                );

        // then
        assertEquals(
                3,
                table.columns().size()
        );

        assertEquals(
                List.of(
                        "id",
                        "email",
                        "name"
                ),
                table.columns()
                        .stream()
                        .map(SqlPreparationContext.Column::name)
                        .toList()
        );
    }

    /*
     * =========================================================
     * Column
     * =========================================================
     */

    @Test
    @DisplayName("nullable 컬럼을 표현할 수 있다")
    void createNullableColumn() {
        // when
        SqlPreparationContext.Column column =
                new SqlPreparationContext.Column(
                        "nickname",
                        varchar(255),
                        true,
                        null,
                        GenerationStrategy.NONE
                );

        // then
        assertTrue(
                column.nullable()
        );
    }

    @Test
    @DisplayName("NOT NULL 컬럼을 표현할 수 있다")
    void createNotNullColumn() {
        // when
        SqlPreparationContext.Column column =
                new SqlPreparationContext.Column(
                        "email",
                        varchar(255),
                        false,
                        null,
                        GenerationStrategy.NONE
                );

        // then
        assertFalse(
                column.nullable()
        );
    }

    @Test
    @DisplayName("컬럼의 DEFAULT 값을 표현할 수 있다")
    void createColumnWithDefaultValue() {
        // given
        SqlPreparationContext.DefaultValue defaultValue =
                new SqlPreparationContext.DefaultValue(
                        DefaultValueType.STRING,
                        "ACTIVE"
                );

        // when
        SqlPreparationContext.Column column =
                new SqlPreparationContext.Column(
                        "status",
                        varchar(20),
                        false,
                        defaultValue,
                        GenerationStrategy.NONE
                );

        // then
        assertEquals(
                DefaultValueType.STRING,
                column.defaultValue().type()
        );

        assertEquals(
                "ACTIVE",
                column.defaultValue().value()
        );
    }

    @Test
    @DisplayName("컬럼의 자동 생성 전략을 표현할 수 있다")
    void createColumnWithGenerationStrategy() {
        // when
        SqlPreparationContext.Column column =
                new SqlPreparationContext.Column(
                        "id",
                        type(TypeFamily.BIGINT),
                        false,
                        null,
                        GenerationStrategy.IDENTITY
                );

        // then
        assertEquals(
                GenerationStrategy.IDENTITY,
                column.generationStrategy()
        );
    }

    /*
     * =========================================================
     * Primary Key
     * =========================================================
     */

    @Test
    @DisplayName("단일 컬럼 Primary Key를 표현할 수 있다")
    void createSinglePrimaryKey() {
        // given
        PrimaryKeyConstraint primaryKey =
                new PrimaryKeyConstraint(
                        List.of("id")
                );

        // when
        SqlPreparationContext.Table table =
                table(
                        "users",
                        List.of(
                                column("id"),
                                column("email")
                        ),
                        List.of(primaryKey)
                );

        // then
        PrimaryKeyConstraint result =
                findConstraint(
                        table,
                        PrimaryKeyConstraint.class
                );

        assertEquals(
                List.of("id"),
                result.columns()
        );
    }

    @Test
    @DisplayName("Composite Primary Key를 표현할 수 있다")
    void createCompositePrimaryKey() {
        // given
        PrimaryKeyConstraint primaryKey =
                new PrimaryKeyConstraint(
                        List.of(
                                "workspace_id",
                                "user_id"
                        )
                );

        // when
        SqlPreparationContext.Table table =
                table(
                        "membership",
                        List.of(
                                column("workspace_id"),
                                column("user_id")
                        ),
                        List.of(primaryKey)
                );

        // then
        PrimaryKeyConstraint result =
                findConstraint(
                        table,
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

    /*
     * =========================================================
     * UNIQUE
     * =========================================================
     */

    @Test
    @DisplayName("단일 컬럼 UNIQUE constraint를 표현할 수 있다")
    void createSingleUniqueConstraint() {
        // given
        UniqueConstraint unique =
                new UniqueConstraint(
                        List.of("email")
                );

        // when
        SqlPreparationContext.Table table =
                table(
                        "users",
                        List.of(
                                column("id"),
                                column("email")
                        ),
                        List.of(unique)
                );

        // then
        UniqueConstraint result =
                findConstraint(
                        table,
                        UniqueConstraint.class
                );

        assertEquals(
                List.of("email"),
                result.columns()
        );
    }

    @Test
    @DisplayName("Composite UNIQUE constraint를 표현할 수 있다")
    void createCompositeUniqueConstraint() {
        // given
        UniqueConstraint unique =
                new UniqueConstraint(
                        List.of(
                                "workspace_id",
                                "user_id"
                        )
                );

        // when
        SqlPreparationContext.Table table =
                table(
                        "membership",
                        List.of(
                                column("workspace_id"),
                                column("user_id")
                        ),
                        List.of(unique)
                );

        // then
        UniqueConstraint result =
                findConstraint(
                        table,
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

    /*
     * =========================================================
     * Foreign Key
     * =========================================================
     */

    @Test
    @DisplayName("단일 컬럼 Foreign Key를 표현할 수 있다")
    void createSingleForeignKey() {
        // given
        ForeignKeyConstraint foreignKey =
                foreignKey(
                        List.of("workspace_id"),
                        "workspace",
                        List.of("id")
                );

        // when
        SqlPreparationContext.Table table =
                table(
                        "users",
                        List.of(
                                column("id"),
                                column("workspace_id")
                        ),
                        List.of(foreignKey)
                );

        // then
        ForeignKeyConstraint result =
                findConstraint(
                        table,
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
    @DisplayName("Composite Foreign Key를 표현할 수 있다")
    void createCompositeForeignKey() {
        // given
        ForeignKeyConstraint foreignKey =
                foreignKey(
                        List.of(
                                "workspace_id",
                                "entity_id"
                        ),
                        "entity",
                        List.of(
                                "workspace_id",
                                "id"
                        )
                );

        // when
        SqlPreparationContext.Table table =
                table(
                        "relation",
                        List.of(
                                column("workspace_id"),
                                column("entity_id")
                        ),
                        List.of(foreignKey)
                );

        // then
        ForeignKeyConstraint result =
                findConstraint(
                        table,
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
                        "id"
                ),
                result.referencedColumns()
        );
    }

    /*
     * =========================================================
     * Constraint Combination
     * =========================================================
     */

    @Test
    @DisplayName("하나의 컬럼은 Primary Key와 Foreign Key에 동시에 참여할 수 있다")
    void columnCanBePrimaryKeyAndForeignKey() {
        // given
        PrimaryKeyConstraint primaryKey =
                new PrimaryKeyConstraint(
                        List.of("workspace_id")
                );

        ForeignKeyConstraint foreignKey =
                foreignKey(
                        List.of("workspace_id"),
                        "workspace",
                        List.of("id")
                );

        // when
        SqlPreparationContext.Table table =
                table(
                        "workspace_detail",
                        List.of(
                                column("workspace_id")
                        ),
                        List.of(
                                primaryKey,
                                foreignKey
                        )
                );

        // then
        assertEquals(
                2,
                table.constraints().size()
        );

        assertEquals(
                List.of("workspace_id"),
                findConstraint(
                        table,
                        PrimaryKeyConstraint.class
                ).columns()
        );

        assertEquals(
                List.of("workspace_id"),
                findConstraint(
                        table,
                        ForeignKeyConstraint.class
                ).localColumns()
        );
    }

    @Test
    @DisplayName("하나의 컬럼은 UNIQUE와 Foreign Key에 동시에 참여할 수 있다")
    void columnCanBeUniqueAndForeignKey() {
        // given
        UniqueConstraint unique =
                new UniqueConstraint(
                        List.of("workspace_id")
                );

        ForeignKeyConstraint foreignKey =
                foreignKey(
                        List.of("workspace_id"),
                        "workspace",
                        List.of("id")
                );

        // when
        SqlPreparationContext.Table table =
                table(
                        "workspace_owner",
                        List.of(
                                column("workspace_id")
                        ),
                        List.of(
                                unique,
                                foreignKey
                        )
                );

        // then
        assertEquals(
                2,
                table.constraints().size()
        );

        assertEquals(
                List.of("workspace_id"),
                findConstraint(
                        table,
                        UniqueConstraint.class
                ).columns()
        );

        assertEquals(
                List.of("workspace_id"),
                findConstraint(
                        table,
                        ForeignKeyConstraint.class
                ).localColumns()
        );
    }

    @Test
    @DisplayName("하나의 컬럼은 여러 constraint에 동시에 참여할 수 있다")
    void columnCanParticipateInMultipleConstraints() {
        // given
        PrimaryKeyConstraint primaryKey =
                new PrimaryKeyConstraint(
                        List.of("id")
                );

        UniqueConstraint unique =
                new UniqueConstraint(
                        List.of("id")
                );

        ForeignKeyConstraint foreignKey =
                foreignKey(
                        List.of("id"),
                        "parent",
                        List.of("id")
                );

        // when
        SqlPreparationContext.Table table =
                table(
                        "child",
                        List.of(
                                column("id")
                        ),
                        List.of(
                                primaryKey,
                                unique,
                                foreignKey
                        )
                );

        // then
        assertEquals(
                3,
                table.constraints().size()
        );

        assertTrue(
                table.constraints()
                        .stream()
                        .anyMatch(
                                PrimaryKeyConstraint.class::isInstance
                        )
        );

        assertTrue(
                table.constraints()
                        .stream()
                        .anyMatch(
                                UniqueConstraint.class::isInstance
                        )
        );

        assertTrue(
                table.constraints()
                        .stream()
                        .anyMatch(
                                ForeignKeyConstraint.class::isInstance
                        )
        );
    }

    @Test
    @DisplayName("하나의 테이블은 여러 대상 테이블을 각각 Foreign Key로 참조할 수 있다")
    void tableCanReferenceMultipleTables() {
        // given
        ForeignKeyConstraint workspaceForeignKey =
                foreignKey(
                        List.of("workspace_id"),
                        "workspace",
                        List.of("id")
                );

        ForeignKeyConstraint userForeignKey =
                foreignKey(
                        List.of("user_id"),
                        "users",
                        List.of("id")
                );

        // when
        SqlPreparationContext.Table table =
                table(
                        "membership",
                        List.of(
                                column("workspace_id"),
                                column("user_id")
                        ),
                        List.of(
                                workspaceForeignKey,
                                userForeignKey
                        )
                );

        // then
        List<ForeignKeyConstraint> foreignKeys =
                findConstraints(
                        table,
                        ForeignKeyConstraint.class
                );

        assertEquals(
                2,
                foreignKeys.size()
        );

        assertEquals(
                "workspace",
                foreignKeys.get(0).referencedTable()
        );

        assertEquals(
                "users",
                foreignKeys.get(1).referencedTable()
        );
    }

    /*
     * =========================================================
     * Foreign Key Options
     * =========================================================
     */

    @Test
    @DisplayName("Foreign Key의 ON DELETE 동작을 표현할 수 있다")
    void foreignKeyCanHaveOnDeleteAction() {
        // when
        ForeignKeyConstraint foreignKey =
                new ForeignKeyConstraint(
                        List.of("workspace_id"),
                        "workspace",
                        List.of("id"),
                        ReferentialAction.CASCADE,
                        ReferentialAction.UNSPECIFIED,
                        ForeignKeyMatchType.UNSPECIFIED,
                        DeferrableOption.UNSPECIFIED
                );

        // then
        assertEquals(
                ReferentialAction.CASCADE,
                foreignKey.onDelete()
        );
    }

    @Test
    @DisplayName("Foreign Key의 ON UPDATE 동작을 표현할 수 있다")
    void foreignKeyCanHaveOnUpdateAction() {
        // when
        ForeignKeyConstraint foreignKey =
                new ForeignKeyConstraint(
                        List.of("workspace_id"),
                        "workspace",
                        List.of("id"),
                        ReferentialAction.UNSPECIFIED,
                        ReferentialAction.CASCADE,
                        ForeignKeyMatchType.UNSPECIFIED,
                        DeferrableOption.UNSPECIFIED
                );

        // then
        assertEquals(
                ReferentialAction.CASCADE,
                foreignKey.onUpdate()
        );
    }

    @Test
    @DisplayName("Foreign Key의 MATCH 옵션을 표현할 수 있다")
    void foreignKeyCanHaveMatchType() {
        // when
        ForeignKeyConstraint foreignKey =
                new ForeignKeyConstraint(
                        List.of(
                                "workspace_id",
                                "entity_id"
                        ),
                        "entity",
                        List.of(
                                "workspace_id",
                                "id"
                        ),
                        ReferentialAction.UNSPECIFIED,
                        ReferentialAction.UNSPECIFIED,
                        ForeignKeyMatchType.FULL,
                        DeferrableOption.UNSPECIFIED
                );

        // then
        assertEquals(
                ForeignKeyMatchType.FULL,
                foreignKey.matchType()
        );
    }

    @Test
    @DisplayName("Foreign Key의 DEFERRABLE 옵션을 표현할 수 있다")
    void foreignKeyCanHaveDeferrableOption() {
        // when
        ForeignKeyConstraint foreignKey =
                new ForeignKeyConstraint(
                        List.of("workspace_id"),
                        "workspace",
                        List.of("id"),
                        ReferentialAction.UNSPECIFIED,
                        ReferentialAction.UNSPECIFIED,
                        ForeignKeyMatchType.UNSPECIFIED,
                        DeferrableOption.INITIALLY_DEFERRED
                );

        // then
        assertEquals(
                DeferrableOption.INITIALLY_DEFERRED,
                foreignKey.deferrable()
        );
    }

    @Test
    @DisplayName("결정되지 않은 Foreign Key 옵션은 UNSPECIFIED로 표현할 수 있다")
    void foreignKeyCanHaveUnspecifiedOptions() {
        // when
        ForeignKeyConstraint foreignKey =
                foreignKey(
                        List.of("workspace_id"),
                        "workspace",
                        List.of("id")
                );

        // then
        assertEquals(
                ReferentialAction.UNSPECIFIED,
                foreignKey.onDelete()
        );

        assertEquals(
                ReferentialAction.UNSPECIFIED,
                foreignKey.onUpdate()
        );

        assertEquals(
                ForeignKeyMatchType.UNSPECIFIED,
                foreignKey.matchType()
        );

        assertEquals(
                DeferrableOption.UNSPECIFIED,
                foreignKey.deferrable()
        );
    }

    /*
     * =========================================================
     * CHECK
     * =========================================================
     */

    @Test
    @DisplayName("CHECK constraint를 표현할 수 있다")
    void createCheckConstraint() {
        // given
        CheckConstraint checkConstraint =
                new CheckConstraint(
                        "age >= 0"
                );

        // when
        SqlPreparationContext.Table table =
                table(
                        "users",
                        List.of(
                                column("id"),
                                column("age")
                        ),
                        List.of(
                                checkConstraint
                        )
                );

        // then
        CheckConstraint result =
                findConstraint(
                        table,
                        CheckConstraint.class
                );

        assertEquals(
                "age >= 0",
                result.expression()
        );
    }

    /*
     * =========================================================
     * Validation
     * =========================================================
     */

    @Test
    @DisplayName("Primary Key에 지정된 컬럼은 테이블에 존재해야 한다")
    void primaryKeyColumnMustExist() {
        // given
        PrimaryKeyConstraint primaryKey =
                new PrimaryKeyConstraint(
                        List.of("missing_id")
                );

        // when / then
        assertThrows(
                IllegalArgumentException.class,
                () -> table(
                        "users",
                        List.of(
                                column("id")
                        ),
                        List.of(
                                primaryKey
                        )
                )
        );
    }

    @Test
    @DisplayName("UNIQUE에 지정된 컬럼은 테이블에 존재해야 한다")
    void uniqueColumnMustExist() {
        // given
        UniqueConstraint unique =
                new UniqueConstraint(
                        List.of("email")
                );

        // when / then
        assertThrows(
                IllegalArgumentException.class,
                () -> table(
                        "users",
                        List.of(
                                column("id")
                        ),
                        List.of(
                                unique
                        )
                )
        );
    }

    @Test
    @DisplayName("Foreign Key의 local column은 테이블에 존재해야 한다")
    void foreignKeyLocalColumnMustExist() {
        // given
        ForeignKeyConstraint foreignKey =
                foreignKey(
                        List.of("workspace_id"),
                        "workspace",
                        List.of("id")
                );

        // when / then
        assertThrows(
                IllegalArgumentException.class,
                () -> table(
                        "users",
                        List.of(
                                column("id")
                        ),
                        List.of(
                                foreignKey
                        )
                )
        );
    }

    @Test
    @DisplayName("Composite Foreign Key의 local column과 referenced column 개수는 같아야 한다")
    void compositeForeignKeyColumnCountMustMatch() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ForeignKeyConstraint(
                        List.of(
                                "workspace_id",
                                "entity_id"
                        ),
                        "entity",
                        List.of(
                                "id"
                        ),
                        ReferentialAction.UNSPECIFIED,
                        ReferentialAction.UNSPECIFIED,
                        ForeignKeyMatchType.UNSPECIFIED,
                        DeferrableOption.UNSPECIFIED
                )
        );
    }

    /*
     * =========================================================
     * Test Fixtures
     * =========================================================
     */

    private SqlPreparationContext.Table table(
            String name,
            List<SqlPreparationContext.Column> columns
    ) {
        return table(
                name,
                columns,
                List.of()
        );
    }

    private SqlPreparationContext.Table table(
            String name,
            List<SqlPreparationContext.Column> columns,
            List<TableConstraint> constraints
    ) {
        return new SqlPreparationContext.Table(
                name,
                columns,
                constraints
        );
    }

    private SqlPreparationContext.Column column(
            String name
    ) {
        return new SqlPreparationContext.Column(
                name,
                type(TypeFamily.BIGINT),
                false,
                null,
                GenerationStrategy.NONE
        );
    }

    private SqlPreparationContext.ColumnType type(
            TypeFamily family
    ) {
        return new SqlPreparationContext.ColumnType(
                family,
                null,
                null,
                null
        );
    }

    private SqlPreparationContext.ColumnType varchar(
            int length
    ) {
        return new SqlPreparationContext.ColumnType(
                TypeFamily.VARCHAR,
                length,
                null,
                null
        );
    }

    private ForeignKeyConstraint foreignKey(
            List<String> localColumns,
            String referencedTable,
            List<String> referencedColumns
    ) {
        return new ForeignKeyConstraint(
                localColumns,
                referencedTable,
                referencedColumns,
                ReferentialAction.UNSPECIFIED,
                ReferentialAction.UNSPECIFIED,
                ForeignKeyMatchType.UNSPECIFIED,
                DeferrableOption.UNSPECIFIED
        );
    }

    private <T extends TableConstraint> T findConstraint(
            SqlPreparationContext.Table table,
            Class<T> constraintType
    ) {
        return table.constraints()
                .stream()
                .filter(constraintType::isInstance)
                .map(constraintType::cast)
                .findFirst()
                .orElseThrow();
    }

    private <T extends TableConstraint> List<T> findConstraints(
            SqlPreparationContext.Table table,
            Class<T> constraintType
    ) {
        return table.constraints()
                .stream()
                .filter(constraintType::isInstance)
                .map(constraintType::cast)
                .toList();
    }
}