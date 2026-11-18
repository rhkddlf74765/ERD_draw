package com.example.ERD_generator.sql.domain.dialect.postgres;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.dialect.postgres.rendering.column.PostgreSqlColumnRenderer;
import com.example.ERD_generator.sql.domain.dialect.postgres.rendering.constraint.PostgreSqlForeignKeyRenderingPolicy;
import com.example.ERD_generator.sql.domain.dialect.postgres.rendering.identifier.PostgreSqlIdentifierRenderer;
import com.example.ERD_generator.sql.domain.dialect.postgres.rendering.table.PostgreSqlTableRenderer;
import com.example.ERD_generator.sql.domain.dialect.postgres.rendering.type.PostgreSqlTypeRenderer;
import com.example.ERD_generator.sql.domain.dialect.postgres.rendering.value.PostgreSqlDefaultValueRenderer;
import com.example.ERD_generator.sql.domain.naming.ConstraintNameGenerator;
import com.example.ERD_generator.sql.domain.preparation.*;
import com.example.ERD_generator.sql.domain.preparation.constraint.CheckConstraint;
import com.example.ERD_generator.sql.domain.preparation.constraint.ForeignKeyConstraint;
import com.example.ERD_generator.sql.domain.preparation.constraint.PrimaryKeyConstraint;
import com.example.ERD_generator.sql.domain.preparation.constraint.UniqueConstraint;
import com.example.ERD_generator.sql.domain.rendering.DialectRenderingProfile;
import com.example.ERD_generator.sql.domain.rendering.constraint.CheckConstraintRenderer;
import com.example.ERD_generator.sql.domain.rendering.constraint.ForeignKeyConstraintRenderer;
import com.example.ERD_generator.sql.domain.rendering.constraint.PrimaryKeyConstraintRenderer;
import com.example.ERD_generator.sql.domain.rendering.constraint.UniqueConstraintRenderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@UnitTest
@DisplayName("PostgreSQL SQL 문법 렌더링")
public class PostgreSqlRenderingTest {

    private final ConstraintNameGenerator nameGenerator =
            new ConstraintNameGenerator();

    private final PostgreSqlIdentifierRenderer identifierRenderer =
            new PostgreSqlIdentifierRenderer();

    private final PostgreSqlForeignKeyRenderingPolicy foreignKeyPolicy =
            new PostgreSqlForeignKeyRenderingPolicy();

    private final DialectRenderingProfile profile =
            new DialectRenderingProfile(
                    SqlDialect.POSTGRESQL,
                    identifierRenderer,
                    nameGenerator,
                    foreignKeyPolicy
            );

    private final PostgreSqlTypeRenderer typeRenderer =
            new PostgreSqlTypeRenderer();

    private final PostgreSqlDefaultValueRenderer defaultValueRenderer =
            new PostgreSqlDefaultValueRenderer();

    private final PostgreSqlColumnRenderer columnRenderer =
            new PostgreSqlColumnRenderer(
                    typeRenderer,
                    defaultValueRenderer
            );

    private final PostgreSqlTableRenderer tableRenderer =
            new PostgreSqlTableRenderer(
                    columnRenderer
            );

    private final PrimaryKeyConstraintRenderer primaryKeyRenderer =
            new PrimaryKeyConstraintRenderer();

    private final UniqueConstraintRenderer uniqueRenderer =
            new UniqueConstraintRenderer();

    private final ForeignKeyConstraintRenderer foreignKeyRenderer =
            new ForeignKeyConstraintRenderer();

    private final CheckConstraintRenderer checkRenderer =
            new CheckConstraintRenderer();

    @Test
    @DisplayName("CREATE TABLE 문을 생성한다")
    void generateCreateTable() {
        SqlPreparationContext.Table table =
                new SqlPreparationContext.Table(
                        "users",
                        List.of(
                                column(
                                        "id",
                                        type(TypeFamily.BIGINT),
                                        false
                                ),
                                column(
                                        "email",
                                        varchar(255),
                                        false
                                )
                        ),
                        List.of()
                );

        String sql =
                tableRenderer.render(
                        table,
                        profile
                );

        assertEquals(
                """
                CREATE TABLE "users" (
                    "id" BIGINT NOT NULL,
                    "email" VARCHAR(255) NOT NULL
                );""",
                sql
        );
    }

    @Test
    @DisplayName("컬럼 정의를 PostgreSQL 문법으로 생성한다")
    void generateColumn() {
        SqlPreparationContext.Column column =
                column(
                        "email",
                        varchar(255),
                        true
                );

        assertEquals(
                "\"email\" VARCHAR(255)",
                columnRenderer.render(
                        column,
                        profile
                )
        );
    }

    @Test
    @DisplayName("데이터 타입을 PostgreSQL 타입으로 변환한다")
    void generateColumnType() {
        assertEquals(
                "INTEGER",
                typeRenderer.render(
                        type(TypeFamily.INTEGER)
                )
        );

        assertEquals(
                "BIGINT",
                typeRenderer.render(
                        type(TypeFamily.BIGINT)
                )
        );

        assertEquals(
                "VARCHAR(255)",
                typeRenderer.render(
                        varchar(255)
                )
        );

        assertEquals(
                "CHAR(10)",
                typeRenderer.render(
                        new SqlPreparationContext.ColumnType(
                                TypeFamily.CHAR,
                                10,
                                null,
                                null
                        )
                )
        );

        assertEquals(
                "TEXT",
                typeRenderer.render(
                        type(TypeFamily.TEXT)
                )
        );

        assertEquals(
                "BOOLEAN",
                typeRenderer.render(
                        type(TypeFamily.BOOLEAN)
                )
        );

        assertEquals(
                "NUMERIC(10, 2)",
                typeRenderer.render(
                        new SqlPreparationContext.ColumnType(
                                TypeFamily.DECIMAL,
                                null,
                                10,
                                2
                        )
                )
        );

        assertEquals(
                "REAL",
                typeRenderer.render(
                        type(TypeFamily.FLOAT)
                )
        );

        assertEquals(
                "DOUBLE PRECISION",
                typeRenderer.render(
                        type(TypeFamily.DOUBLE)
                )
        );

        assertEquals(
                "DATE",
                typeRenderer.render(
                        type(TypeFamily.DATE)
                )
        );

        assertEquals(
                "TIMESTAMP",
                typeRenderer.render(
                        type(TypeFamily.TIMESTAMP)
                )
        );

        assertEquals(
                "UUID",
                typeRenderer.render(
                        type(TypeFamily.UUID)
                )
        );
    }

    @Test
    @DisplayName("NOT NULL을 생성한다")
    void generateNotNull() {
        SqlPreparationContext.Column column =
                column(
                        "email",
                        varchar(255),
                        false
                );

        assertEquals(
                "\"email\" VARCHAR(255) NOT NULL",
                columnRenderer.render(
                        column,
                        profile
                )
        );
    }

    @Test
    @DisplayName("DEFAULT 값을 생성한다")
    void generateDefaultValue() {
        assertEquals(
                "100",
                defaultValueRenderer.render(
                        new SqlPreparationContext.DefaultValue(
                                DefaultValueType.NUMBER,
                                "100"
                        )
                )
        );

        assertEquals(
                "TRUE",
                defaultValueRenderer.render(
                        new SqlPreparationContext.DefaultValue(
                                DefaultValueType.BOOLEAN,
                                "true"
                        )
                )
        );

        assertEquals(
                "NULL",
                defaultValueRenderer.render(
                        new SqlPreparationContext.DefaultValue(
                                DefaultValueType.NULL,
                                null
                        )
                )
        );

        assertEquals(
                "CURRENT_DATE",
                defaultValueRenderer.render(
                        new SqlPreparationContext.DefaultValue(
                                DefaultValueType.CURRENT_DATE,
                                null
                        )
                )
        );

        assertEquals(
                "CURRENT_TIMESTAMP",
                defaultValueRenderer.render(
                        new SqlPreparationContext.DefaultValue(
                                DefaultValueType.CURRENT_TIMESTAMP,
                                null
                        )
                )
        );
    }

    @Test
    @DisplayName("문자열 DEFAULT 값에 적절한 literal 표현을 적용한다")
    void generateStringDefaultValue() {
        assertEquals(
                "'ACTIVE'",
                defaultValueRenderer.render(
                        new SqlPreparationContext.DefaultValue(
                                DefaultValueType.STRING,
                                "ACTIVE"
                        )
                )
        );

        assertEquals(
                "'O''Reilly'",
                defaultValueRenderer.render(
                        new SqlPreparationContext.DefaultValue(
                                DefaultValueType.STRING,
                                "O'Reilly"
                        )
                )
        );
    }

    @Test
    @DisplayName("IDENTITY 컬럼을 PostgreSQL 문법으로 생성한다")
    void generateIdentity() {
        SqlPreparationContext.Column column =
                new SqlPreparationContext.Column(
                        "id",
                        type(TypeFamily.BIGINT),
                        false,
                        null,
                        GenerationStrategy.IDENTITY
                );

        assertEquals(
                "\"id\" BIGINT GENERATED BY DEFAULT AS IDENTITY NOT NULL",
                columnRenderer.render(
                        column,
                        profile
                )
        );
    }

    @Test
    @DisplayName("Primary Key constraint를 생성한다")
    void generatePrimaryKey() {
        PrimaryKeyConstraint constraint =
                new PrimaryKeyConstraint(
                        List.of("id")
                );

        String name =
                nameGenerator.primaryKey(
                        "users",
                        SqlDialect.POSTGRESQL
                );

        assertEquals(
                "ALTER TABLE \"users\" ADD CONSTRAINT \""
                        + name
                        + "\" PRIMARY KEY (\"id\");",
                primaryKeyRenderer.render(
                        "users",
                        constraint,
                        1,
                        profile
                )
        );
    }

    @Test
    @DisplayName("Composite Primary Key constraint를 생성한다")
    void generateCompositePrimaryKey() {
        PrimaryKeyConstraint constraint =
                new PrimaryKeyConstraint(
                        List.of(
                                "workspace_id",
                                "user_id"
                        )
                );

        String name =
                nameGenerator.primaryKey(
                        "membership",
                        SqlDialect.POSTGRESQL
                );

        assertEquals(
                "ALTER TABLE \"membership\" ADD CONSTRAINT \""
                        + name
                        + "\" PRIMARY KEY (\"workspace_id\", \"user_id\");",
                primaryKeyRenderer.render(
                        "membership",
                        constraint,
                        1,
                        profile
                )
        );
    }

    @Test
    @DisplayName("UNIQUE constraint를 생성한다")
    void generateUniqueConstraint() {
        UniqueConstraint constraint =
                new UniqueConstraint(
                        List.of("email")
                );

        String name =
                nameGenerator.unique(
                        "users",
                        List.of("email"),
                        SqlDialect.POSTGRESQL
                );

        assertEquals(
                "ALTER TABLE \"users\" ADD CONSTRAINT \""
                        + name
                        + "\" UNIQUE (\"email\");",
                uniqueRenderer.render(
                        "users",
                        constraint,
                        1,
                        profile
                )
        );
    }

    @Test
    @DisplayName("Composite UNIQUE constraint를 생성한다")
    void generateCompositeUniqueConstraint() {
        UniqueConstraint constraint =
                new UniqueConstraint(
                        List.of(
                                "workspace_id",
                                "user_id"
                        )
                );

        String name =
                nameGenerator.unique(
                        "membership",
                        constraint.columns(),
                        SqlDialect.POSTGRESQL
                );

        assertEquals(
                "ALTER TABLE \"membership\" ADD CONSTRAINT \""
                        + name
                        + "\" UNIQUE (\"workspace_id\", \"user_id\");",
                uniqueRenderer.render(
                        "membership",
                        constraint,
                        1,
                        profile
                )
        );
    }

    @Test
    @DisplayName("Foreign Key constraint를 생성한다")
    void generateForeignKeyConstraint() {
        ForeignKeyConstraint constraint =
                foreignKey(
                        List.of("user_id"),
                        "users",
                        List.of("id")
                );

        String name =
                nameGenerator.foreignKey(
                        "orders",
                        constraint.localColumns(),
                        constraint.referencedTable(),
                        SqlDialect.POSTGRESQL
                );

        assertEquals(
                "ALTER TABLE \"orders\" ADD CONSTRAINT \""
                        + name
                        + "\" FOREIGN KEY (\"user_id\") REFERENCES \"users\" (\"id\");",
                foreignKeyRenderer.render(
                        "orders",
                        constraint,
                        1,
                        profile
                )
        );
    }

    @Test
    @DisplayName("Composite Foreign Key constraint를 생성한다")
    void generateCompositeForeignKeyConstraint() {
        ForeignKeyConstraint constraint =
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

        String name =
                nameGenerator.foreignKey(
                        "relation",
                        constraint.localColumns(),
                        constraint.referencedTable(),
                        SqlDialect.POSTGRESQL
                );

        assertEquals(
                "ALTER TABLE \"relation\" ADD CONSTRAINT \""
                        + name
                        + "\" FOREIGN KEY (\"workspace_id\", \"entity_id\") "
                        + "REFERENCES \"entity\" (\"workspace_id\", \"id\");",
                foreignKeyRenderer.render(
                        "relation",
                        constraint,
                        1,
                        profile
                )
        );
    }

    @Test
    @DisplayName("Foreign Key의 ON DELETE 동작을 생성한다")
    void generateOnDelete() {
        assertEquals(
                " ON DELETE CASCADE",
                foreignKeyPolicy.renderOnDelete(
                        ReferentialAction.CASCADE
                )
        );
    }

    @Test
    @DisplayName("Foreign Key의 ON UPDATE 동작을 생성한다")
    void generateOnUpdate() {
        assertEquals(
                " ON UPDATE SET NULL",
                foreignKeyPolicy.renderOnUpdate(
                        ReferentialAction.SET_NULL
                )
        );
    }

    @Test
    @DisplayName("Foreign Key의 MATCH 옵션을 생성한다")
    void generateMatchType() {
        assertEquals(
                " MATCH SIMPLE",
                foreignKeyPolicy.renderMatch(
                        ForeignKeyMatchType.SIMPLE
                )
        );

        assertEquals(
                " MATCH FULL",
                foreignKeyPolicy.renderMatch(
                        ForeignKeyMatchType.FULL
                )
        );
    }

    @Test
    @DisplayName("Foreign Key의 DEFERRABLE 옵션을 생성한다")
    void generateDeferrableOption() {
        assertEquals(
                " NOT DEFERRABLE",
                foreignKeyPolicy.renderDeferrable(
                        DeferrableOption.NOT_DEFERRABLE
                )
        );

        assertEquals(
                " DEFERRABLE INITIALLY IMMEDIATE",
                foreignKeyPolicy.renderDeferrable(
                        DeferrableOption.INITIALLY_IMMEDIATE
                )
        );

        assertEquals(
                " DEFERRABLE INITIALLY DEFERRED",
                foreignKeyPolicy.renderDeferrable(
                        DeferrableOption.INITIALLY_DEFERRED
                )
        );
    }

    @Test
    @DisplayName("CHECK constraint를 생성한다")
    void generateCheckConstraint() {
        CheckConstraint constraint =
                new CheckConstraint(
                        "\"age\" >= 0"
                );

        String name =
                nameGenerator.check(
                        "users",
                        1,
                        SqlDialect.POSTGRESQL
                );

        assertEquals(
                "ALTER TABLE \"users\" ADD CONSTRAINT \""
                        + name
                        + "\" CHECK (\"age\" >= 0);",
                checkRenderer.render(
                        "users",
                        constraint,
                        1,
                        profile
                )
        );
    }

    @Test
    @DisplayName("UNSPECIFIED 옵션은 SQL에 출력하지 않는다")
    void ignoreUnspecifiedOption() {
        assertEquals(
                "",
                foreignKeyPolicy.renderMatch(
                        ForeignKeyMatchType.UNSPECIFIED
                )
        );

        assertEquals(
                "",
                foreignKeyPolicy.renderOnDelete(
                        ReferentialAction.UNSPECIFIED
                )
        );

        assertEquals(
                "",
                foreignKeyPolicy.renderOnUpdate(
                        ReferentialAction.UNSPECIFIED
                )
        );

        assertEquals(
                "",
                foreignKeyPolicy.renderDeferrable(
                        DeferrableOption.UNSPECIFIED
                )
        );
    }

    @Test
    @DisplayName("constraint 이름을 SQL에 포함한다")
    void generateNamedConstraint() {
        UniqueConstraint constraint =
                new UniqueConstraint(
                        List.of("email")
                );

        String expectedName =
                nameGenerator.unique(
                        "users",
                        constraint.columns(),
                        SqlDialect.POSTGRESQL
                );

        String sql =
                uniqueRenderer.render(
                        "users",
                        constraint,
                        1,
                        profile
                );

        assertTrue(
                sql.contains(
                        "CONSTRAINT \""
                                + expectedName
                                + "\""
                )
        );
    }

    private SqlPreparationContext.Column column(
            String name,
            SqlPreparationContext.ColumnType type,
            boolean nullable
    ) {
        return new SqlPreparationContext.Column(
                name,
                type,
                nullable,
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
}
