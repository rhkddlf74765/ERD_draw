package com.example.ERD_generator.sql.domain.dialect.postgres;

import com.example.ERD_generator.support.UnitTest;
import com.example.ERD_generator.sql.domain.dialect.SqlDialect;
import com.example.ERD_generator.sql.domain.dialect.postgres.PostgreSqlGenerator;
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
import com.example.ERD_generator.sql.domain.rendering.constraint.*;
import com.example.ERD_generator.sql.domain.rendering.table.TableRenderer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@UnitTest
@DisplayName("PostgreSQL DDL 생성")
class PostgreSqlGeneratorTest {

    @Test
    @DisplayName("SqlPreparationContext 전체를 PostgreSQL DDL로 변환한다")
    void generatePostgreSqlFromPreparationContext() {
        ConstraintNameGenerator nameGenerator =
                new ConstraintNameGenerator();

        DialectRenderingProfile profile =
                new DialectRenderingProfile(
                        SqlDialect.POSTGRESQL,
                        new PostgreSqlIdentifierRenderer(),
                        nameGenerator,
                        new PostgreSqlForeignKeyRenderingPolicy()
                );

        PostgreSqlColumnRenderer columnRenderer =
                new PostgreSqlColumnRenderer(
                        new PostgreSqlTypeRenderer(),
                        new PostgreSqlDefaultValueRenderer()
                );

        TableRenderer tableRenderer =
                new PostgreSqlTableRenderer(
                        columnRenderer
                );

        ConstraintRendererDispatcher dispatcher =
                new ConstraintRendererDispatcher(
                        List.of(
                                new PrimaryKeyConstraintRenderer(),
                                new UniqueConstraintRenderer(),
                                new ForeignKeyConstraintRenderer(),
                                new CheckConstraintRenderer()
                        )
                );

        PostgreSqlGenerator generator =
                new PostgreSqlGenerator(
                        tableRenderer,
                        dispatcher,
                        profile
                );

        SqlPreparationContext context =
                createContext();

        List<String> result =
                generator.generate(
                        context
                );

        String workspacePkName =
                nameGenerator.primaryKey(
                        "workspace",
                        SqlDialect.POSTGRESQL
                );

        String usersPkName =
                nameGenerator.primaryKey(
                        "users",
                        SqlDialect.POSTGRESQL
                );

        String usersUniqueName =
                nameGenerator.unique(
                        "users",
                        List.of("email"),
                        SqlDialect.POSTGRESQL
                );

        String usersForeignKeyName =
                nameGenerator.foreignKey(
                        "users",
                        List.of("workspace_id"),
                        "workspace",
                        SqlDialect.POSTGRESQL
                );

        String usersCheckName =
                nameGenerator.check(
                        "users",
                        1,
                        SqlDialect.POSTGRESQL
                );

        assertEquals(
                List.of(
                        """
                        CREATE TABLE "workspace" (
                            "id" BIGINT NOT NULL,
                            "name" VARCHAR(100) NOT NULL
                        );""",

                        """
                        CREATE TABLE "users" (
                            "id" BIGINT GENERATED BY DEFAULT AS IDENTITY NOT NULL,
                            "workspace_id" BIGINT NOT NULL,
                            "email" VARCHAR(255) NOT NULL,
                            "status" VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
                        );""",

                        "ALTER TABLE \"workspace\" ADD CONSTRAINT \""
                                + workspacePkName
                                + "\" PRIMARY KEY (\"id\");",

                        "ALTER TABLE \"users\" ADD CONSTRAINT \""
                                + usersPkName
                                + "\" PRIMARY KEY (\"id\");",

                        "ALTER TABLE \"users\" ADD CONSTRAINT \""
                                + usersUniqueName
                                + "\" UNIQUE (\"email\");",

                        "ALTER TABLE \"users\" ADD CONSTRAINT \""
                                + usersCheckName
                                + "\" CHECK (\"status\" <> '');",

                        "ALTER TABLE \"users\" ADD CONSTRAINT \""
                                + usersForeignKeyName
                                + "\" FOREIGN KEY (\"workspace_id\") "
                                + "REFERENCES \"workspace\" (\"id\")"
                                + " MATCH SIMPLE"
                                + " ON DELETE CASCADE"
                                + " DEFERRABLE INITIALLY IMMEDIATE"
                                + ";"
                ),
                result
        );
    }

    @Test
    @DisplayName("복수 테이블과 복합 constraint가 포함된 Context를 PostgreSQL DDL로 변환한다")
    void generateComplexPostgreSqlFromPreparationContext() {
        // given
        ConstraintNameGenerator nameGenerator =
                new ConstraintNameGenerator();

        DialectRenderingProfile profile =
                new DialectRenderingProfile(
                        SqlDialect.POSTGRESQL,
                        new PostgreSqlIdentifierRenderer(),
                        nameGenerator,
                        new PostgreSqlForeignKeyRenderingPolicy()
                );

        PostgreSqlColumnRenderer columnRenderer =
                new PostgreSqlColumnRenderer(
                        new PostgreSqlTypeRenderer(),
                        new PostgreSqlDefaultValueRenderer()
                );

        TableRenderer tableRenderer =
                new PostgreSqlTableRenderer(
                        columnRenderer
                );

        ConstraintRendererDispatcher dispatcher =
                new ConstraintRendererDispatcher(
                        List.of(
                                new PrimaryKeyConstraintRenderer(),
                                new UniqueConstraintRenderer(),
                                new ForeignKeyConstraintRenderer(),
                                new CheckConstraintRenderer()
                        )
                );

        PostgreSqlGenerator generator =
                new PostgreSqlGenerator(
                        tableRenderer,
                        dispatcher,
                        profile
                );

        SqlPreparationContext context =
                createComplexContext();

        // when
        List<String> result =
                generator.generate(context);

        // then
        String workspacePk =
                nameGenerator.primaryKey(
                        "workspace",
                        SqlDialect.POSTGRESQL
                );

        String entityPk =
                nameGenerator.primaryKey(
                        "entity",
                        SqlDialect.POSTGRESQL
                );

        String entityUnique =
                nameGenerator.unique(
                        "entity",
                        List.of(
                                "workspace_id",
                                "name"
                        ),
                        SqlDialect.POSTGRESQL
                );

        String relationPk =
                nameGenerator.primaryKey(
                        "relation",
                        SqlDialect.POSTGRESQL
                );

        String sourceForeignKey =
                nameGenerator.foreignKey(
                        "relation",
                        List.of(
                                "workspace_id",
                                "source_entity_id"
                        ),
                        "entity",
                        SqlDialect.POSTGRESQL
                );

        String targetForeignKey =
                nameGenerator.foreignKey(
                        "relation",
                        List.of(
                                "workspace_id",
                                "target_entity_id"
                        ),
                        "entity",
                        SqlDialect.POSTGRESQL
                );

        String relationUnique =
                nameGenerator.unique(
                        "relation",
                        List.of(
                                "workspace_id",
                                "relation_type"
                        ),
                        SqlDialect.POSTGRESQL
                );

        String firstCheck =
                nameGenerator.check(
                        "relation",
                        1,
                        SqlDialect.POSTGRESQL
                );

        String secondCheck =
                nameGenerator.check(
                        "relation",
                        2,
                        SqlDialect.POSTGRESQL
                );

        assertEquals(
                List.of(
                        """
                        CREATE TABLE "workspace" (
                            "id" BIGINT NOT NULL,
                            "name" VARCHAR(100) NOT NULL
                        );""",

                        """
                        CREATE TABLE "entity" (
                            "workspace_id" BIGINT NOT NULL,
                            "entity_id" BIGINT NOT NULL,
                            "name" VARCHAR(100) NOT NULL
                        );""",

                        """
                        CREATE TABLE "relation" (
                            "workspace_id" BIGINT NOT NULL,
                            "source_entity_id" BIGINT NOT NULL,
                            "target_entity_id" BIGINT NOT NULL,
                            "relation_type" VARCHAR(50) NOT NULL
                        );""",

                        "ALTER TABLE \"workspace\" ADD CONSTRAINT \""
                                + workspacePk
                                + "\" PRIMARY KEY (\"id\");",

                        "ALTER TABLE \"entity\" ADD CONSTRAINT \""
                                + entityPk
                                + "\" PRIMARY KEY (\"workspace_id\", \"entity_id\");",

                        "ALTER TABLE \"relation\" ADD CONSTRAINT \""
                                + relationPk
                                + "\" PRIMARY KEY (\"workspace_id\", \"source_entity_id\", \"target_entity_id\");",

                        "ALTER TABLE \"entity\" ADD CONSTRAINT \""
                                + entityUnique
                                + "\" UNIQUE (\"workspace_id\", \"name\");",

                        "ALTER TABLE \"relation\" ADD CONSTRAINT \""
                                + relationUnique
                                + "\" UNIQUE (\"workspace_id\", \"relation_type\");",

                        "ALTER TABLE \"relation\" ADD CONSTRAINT \""
                                + firstCheck
                                + "\" CHECK (\"source_entity_id\" <> \"target_entity_id\");",

                        "ALTER TABLE \"relation\" ADD CONSTRAINT \""
                                + secondCheck
                                + "\" CHECK (\"relation_type\" <> '');",

                        "ALTER TABLE \"relation\" ADD CONSTRAINT \""
                                + sourceForeignKey
                                + "\" FOREIGN KEY (\"workspace_id\", \"source_entity_id\")"
                                + " REFERENCES \"entity\" (\"workspace_id\", \"entity_id\")"
                                + " ON DELETE CASCADE;",

                        "ALTER TABLE \"relation\" ADD CONSTRAINT \""
                                + targetForeignKey
                                + "\" FOREIGN KEY (\"workspace_id\", \"target_entity_id\")"
                                + " REFERENCES \"entity\" (\"workspace_id\", \"entity_id\")"
                                + " ON DELETE CASCADE;"
                ),
                result
        );
    }

    @Test
    @DisplayName("Foreign Key는 참조 대상 Primary Key가 생성된 이후 생성되어야 한다")
    void generateForeignKeysAfterReferencedPrimaryKeys() {
        ConstraintNameGenerator nameGenerator =
                new ConstraintNameGenerator();

        DialectRenderingProfile profile =
                new DialectRenderingProfile(
                        SqlDialect.POSTGRESQL,
                        new PostgreSqlIdentifierRenderer(),
                        nameGenerator,
                        new PostgreSqlForeignKeyRenderingPolicy()
                );

        PostgreSqlColumnRenderer columnRenderer =
                new PostgreSqlColumnRenderer(
                        new PostgreSqlTypeRenderer(),
                        new PostgreSqlDefaultValueRenderer()
                );

        TableRenderer tableRenderer =
                new PostgreSqlTableRenderer(
                        columnRenderer
                );

        ConstraintRendererDispatcher dispatcher =
                new ConstraintRendererDispatcher(
                        List.of(
                                new PrimaryKeyConstraintRenderer(),
                                new UniqueConstraintRenderer(),
                                new ForeignKeyConstraintRenderer(),
                                new CheckConstraintRenderer()
                        )
                );

        PostgreSqlGenerator generator =
                new PostgreSqlGenerator(
                        tableRenderer,
                        dispatcher,
                        profile
                );

        List<String> statements =
                generator.generate(
                        createContextWithJunctionTableBeforeReferencedTable()
                );

        int storePrimaryKey =
                indexOfStatementContaining(
                        statements,
                        "ALTER TABLE \"Store\"",
                        "PRIMARY KEY"
                );

        int providesForeignKeyToStore =
                indexOfStatementContaining(
                        statements,
                        "ALTER TABLE \"provides\"",
                        "FOREIGN KEY (\"Store.store_id\")",
                        "REFERENCES \"Store\" (\"store_id\")"
                );

        int lastPrimaryKey =
                lastIndexOfStatementContaining(
                        statements,
                        "PRIMARY KEY"
                );

        int firstForeignKey =
                indexOfStatementContaining(
                        statements,
                        "FOREIGN KEY"
                );

        assertTrue(
                storePrimaryKey < providesForeignKeyToStore,
                "Store PK must be generated before provides FK references Store.store_id."
        );

        assertTrue(
                lastPrimaryKey < firstForeignKey,
                "All primary keys must be generated before any foreign key."
        );
    }

    private SqlPreparationContext createContext() {
        SqlPreparationContext.Table workspace =
                new SqlPreparationContext.Table(
                        "workspace",
                        List.of(
                                new SqlPreparationContext.Column(
                                        "id",
                                        type(TypeFamily.BIGINT),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                ),
                                new SqlPreparationContext.Column(
                                        "name",
                                        varchar(100),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                )
                        ),
                        List.of(
                                new PrimaryKeyConstraint(
                                        List.of("id")
                                )
                        )
                );

        SqlPreparationContext.Table users =
                new SqlPreparationContext.Table(
                        "users",
                        List.of(
                                new SqlPreparationContext.Column(
                                        "id",
                                        type(TypeFamily.BIGINT),
                                        false,
                                        null,
                                        GenerationStrategy.IDENTITY
                                ),
                                new SqlPreparationContext.Column(
                                        "workspace_id",
                                        type(TypeFamily.BIGINT),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                ),
                                new SqlPreparationContext.Column(
                                        "email",
                                        varchar(255),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                ),
                                new SqlPreparationContext.Column(
                                        "status",
                                        varchar(20),
                                        false,
                                        new SqlPreparationContext.DefaultValue(
                                                DefaultValueType.STRING,
                                                "ACTIVE"
                                        ),
                                        GenerationStrategy.NONE
                                )
                        ),
                        List.of(
                                new PrimaryKeyConstraint(
                                        List.of("id")
                                ),

                                new UniqueConstraint(
                                        List.of("email")
                                ),

                                new ForeignKeyConstraint(
                                        List.of("workspace_id"),
                                        "workspace",
                                        List.of("id"),
                                        ReferentialAction.CASCADE,
                                        ReferentialAction.UNSPECIFIED,
                                        ForeignKeyMatchType.SIMPLE,
                                        DeferrableOption.INITIALLY_IMMEDIATE
                                ),

                                new CheckConstraint(
                                        "\"status\" <> ''"
                                )
                        )
                );

        return new SqlPreparationContext(
                List.of(
                        workspace,
                        users
                )
        );
    }

    private SqlPreparationContext createComplexContext() {

        SqlPreparationContext.Table workspace =
                new SqlPreparationContext.Table(
                        "workspace",
                        List.of(
                                new SqlPreparationContext.Column(
                                        "id",
                                        type(TypeFamily.BIGINT),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                ),
                                new SqlPreparationContext.Column(
                                        "name",
                                        varchar(100),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                )
                        ),
                        List.of(
                                new PrimaryKeyConstraint(
                                        List.of("id")
                                )
                        )
                );

        SqlPreparationContext.Table entity =
                new SqlPreparationContext.Table(
                        "entity",
                        List.of(
                                new SqlPreparationContext.Column(
                                        "workspace_id",
                                        type(TypeFamily.BIGINT),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                ),
                                new SqlPreparationContext.Column(
                                        "entity_id",
                                        type(TypeFamily.BIGINT),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                ),
                                new SqlPreparationContext.Column(
                                        "name",
                                        varchar(100),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                )
                        ),
                        List.of(
                                new PrimaryKeyConstraint(
                                        List.of(
                                                "workspace_id",
                                                "entity_id"
                                        )
                                ),

                                new UniqueConstraint(
                                        List.of(
                                                "workspace_id",
                                                "name"
                                        )
                                )
                        )
                );

        SqlPreparationContext.Table relation =
                new SqlPreparationContext.Table(
                        "relation",
                        List.of(
                                new SqlPreparationContext.Column(
                                        "workspace_id",
                                        type(TypeFamily.BIGINT),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                ),
                                new SqlPreparationContext.Column(
                                        "source_entity_id",
                                        type(TypeFamily.BIGINT),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                ),
                                new SqlPreparationContext.Column(
                                        "target_entity_id",
                                        type(TypeFamily.BIGINT),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                ),
                                new SqlPreparationContext.Column(
                                        "relation_type",
                                        varchar(50),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                )
                        ),
                        List.of(
                                new PrimaryKeyConstraint(
                                        List.of(
                                                "workspace_id",
                                                "source_entity_id",
                                                "target_entity_id"
                                        )
                                ),

                                new ForeignKeyConstraint(
                                        List.of(
                                                "workspace_id",
                                                "source_entity_id"
                                        ),
                                        "entity",
                                        List.of(
                                                "workspace_id",
                                                "entity_id"
                                        ),
                                        ReferentialAction.CASCADE,
                                        ReferentialAction.UNSPECIFIED,
                                        ForeignKeyMatchType.UNSPECIFIED,
                                        DeferrableOption.UNSPECIFIED
                                ),

                                new ForeignKeyConstraint(
                                        List.of(
                                                "workspace_id",
                                                "target_entity_id"
                                        ),
                                        "entity",
                                        List.of(
                                                "workspace_id",
                                                "entity_id"
                                        ),
                                        ReferentialAction.CASCADE,
                                        ReferentialAction.UNSPECIFIED,
                                        ForeignKeyMatchType.UNSPECIFIED,
                                        DeferrableOption.UNSPECIFIED
                                ),

                                new UniqueConstraint(
                                        List.of(
                                                "workspace_id",
                                                "relation_type"
                                        )
                                ),

                                new CheckConstraint(
                                        "\"source_entity_id\" <> \"target_entity_id\""
                                ),

                                new CheckConstraint(
                                        "\"relation_type\" <> ''"
                                )
                        )
                );

        return new SqlPreparationContext(
                List.of(
                        workspace,
                        entity,
                        relation
                )
        );
    }

    private SqlPreparationContext createContextWithJunctionTableBeforeReferencedTable() {
        SqlPreparationContext.Table dish =
                new SqlPreparationContext.Table(
                        "Dish",
                        List.of(
                                new SqlPreparationContext.Column(
                                        "dish_id",
                                        type(TypeFamily.INTEGER),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                )
                        ),
                        List.of(
                                new PrimaryKeyConstraint(
                                        List.of("dish_id")
                                )
                        )
                );

        SqlPreparationContext.Table manager =
                new SqlPreparationContext.Table(
                        "Manager",
                        List.of(
                                new SqlPreparationContext.Column(
                                        "mgr_id",
                                        type(TypeFamily.INTEGER),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                )
                        ),
                        List.of(
                                new PrimaryKeyConstraint(
                                        List.of("mgr_id")
                                )
                        )
                );

        SqlPreparationContext.Table provides =
                new SqlPreparationContext.Table(
                        "provides",
                        List.of(
                                new SqlPreparationContext.Column(
                                        "Store.store_id",
                                        type(TypeFamily.INTEGER),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                ),
                                new SqlPreparationContext.Column(
                                        "Dish.dish_id",
                                        type(TypeFamily.INTEGER),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                )
                        ),
                        List.of(
                                new PrimaryKeyConstraint(
                                        List.of(
                                                "Store.store_id",
                                                "Dish.dish_id"
                                        )
                                ),
                                new ForeignKeyConstraint(
                                        List.of("Store.store_id"),
                                        "Store",
                                        List.of("store_id"),
                                        ReferentialAction.UNSPECIFIED,
                                        ReferentialAction.UNSPECIFIED,
                                        ForeignKeyMatchType.UNSPECIFIED,
                                        DeferrableOption.UNSPECIFIED
                                ),
                                new ForeignKeyConstraint(
                                        List.of("Dish.dish_id"),
                                        "Dish",
                                        List.of("dish_id"),
                                        ReferentialAction.UNSPECIFIED,
                                        ReferentialAction.UNSPECIFIED,
                                        ForeignKeyMatchType.UNSPECIFIED,
                                        DeferrableOption.UNSPECIFIED
                                )
                        )
                );

        SqlPreparationContext.Table store =
                new SqlPreparationContext.Table(
                        "Store",
                        List.of(
                                new SqlPreparationContext.Column(
                                        "store_id",
                                        type(TypeFamily.INTEGER),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                ),
                                new SqlPreparationContext.Column(
                                        "Manager.mgr_id",
                                        type(TypeFamily.INTEGER),
                                        false,
                                        null,
                                        GenerationStrategy.NONE
                                )
                        ),
                        List.of(
                                new PrimaryKeyConstraint(
                                        List.of("store_id")
                                ),
                                new ForeignKeyConstraint(
                                        List.of("Manager.mgr_id"),
                                        "Manager",
                                        List.of("mgr_id"),
                                        ReferentialAction.UNSPECIFIED,
                                        ReferentialAction.UNSPECIFIED,
                                        ForeignKeyMatchType.UNSPECIFIED,
                                        DeferrableOption.UNSPECIFIED
                                )
                        )
                );

        return new SqlPreparationContext(
                List.of(
                        dish,
                        manager,
                        provides,
                        store
                )
        );
    }

    private int indexOfStatementContaining(
            List<String> statements,
            String... fragments
    ) {
        for (int index = 0; index < statements.size(); index++) {
            if (containsAll(
                    statements.get(index),
                    fragments
            )) {
                return index;
            }
        }

        throw new AssertionError(
                "SQL statement not found: "
                        + String.join(
                        ", ",
                        fragments
                )
        );
    }

    private int lastIndexOfStatementContaining(
            List<String> statements,
            String fragment
    ) {
        for (int index = statements.size() - 1; index >= 0; index--) {
            if (statements.get(index).contains(fragment)) {
                return index;
            }
        }

        throw new AssertionError(
                "SQL statement not found: "
                        + fragment
        );
    }

    private boolean containsAll(
            String statement,
            String... fragments
    ) {
        for (String fragment : fragments) {
            if (!statement.contains(fragment)) {
                return false;
            }
        }

        return true;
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
}
