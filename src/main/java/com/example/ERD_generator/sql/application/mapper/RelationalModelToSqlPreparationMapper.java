package com.example.ERD_generator.sql.application.mapper;

import com.example.ERD_generator.relationalModel.snapshot.ColumnSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.ColumnTypeSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.RelationalModelSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.RelationalTypeFamily;
import com.example.ERD_generator.relationalModel.snapshot.TableSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.ColumnConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.DefaultValueConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.DefaultValueTypeSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.NotNullConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.TableConstraintSnapshot;
import com.example.ERD_generator.sql.application.mapper.constraint.TableConstraintPreparationMapper;
import com.example.ERD_generator.sql.domain.preparation.DefaultValueType;
import com.example.ERD_generator.sql.domain.preparation.GenerationStrategy;
import com.example.ERD_generator.sql.domain.preparation.SqlPreparationContext;
import com.example.ERD_generator.sql.domain.preparation.TypeFamily;
import com.example.ERD_generator.sql.domain.preparation.constraint.TableConstraint;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class RelationalModelToSqlPreparationMapper {

    private final Map<
            Class<? extends TableConstraintSnapshot>,
            TableConstraintPreparationMapper<
                    ? extends TableConstraintSnapshot>
            > tableConstraintMappers;

    public RelationalModelToSqlPreparationMapper(
            List<TableConstraintPreparationMapper<
                    ? extends TableConstraintSnapshot>> mappers
    ) {
        Objects.requireNonNull(
                mappers,
                "TableConstraintPreparationMapper list must not be null."
        );

        Map<
                Class<? extends TableConstraintSnapshot>,
                TableConstraintPreparationMapper<
                        ? extends TableConstraintSnapshot>
                > registry =
                new HashMap<>();

        for (TableConstraintPreparationMapper<
                ? extends TableConstraintSnapshot> mapper
                : mappers) {

            TableConstraintPreparationMapper<
                    ? extends TableConstraintSnapshot> previous =
                    registry.put(
                            mapper.sourceType(),
                            mapper
                    );

            if (previous != null) {
                throw new IllegalArgumentException(
                        "A mapper for the same TableConstraintSnapshot "
                                + "is registered twice: "
                                + mapper.sourceType().getName()
                );
            }
        }

        this.tableConstraintMappers =
                Map.copyOf(registry);
    }

    /*
     * =========================================================
     * Root
     * =========================================================
     */

    public SqlPreparationContext toContext(
            RelationalModelSnapshot snapshot
    ) {
        Objects.requireNonNull(
                snapshot,
                "RelationalModelSnapshot must not be null."
        );

        List<SqlPreparationContext.Table> tables =
                snapshot.tables()
                        .stream()
                        .map(this::toTable)
                        .toList();

        return new SqlPreparationContext(
                tables
        );
    }

    /*
     * =========================================================
     * Table
     * =========================================================
     */

    private SqlPreparationContext.Table toTable(
            TableSnapshot snapshot
    ) {
        List<SqlPreparationContext.Column> columns =
                snapshot.columns()
                        .stream()
                        .map(this::toColumn)
                        .toList();

        List<TableConstraint> constraints =
                snapshot.constraints()
                        .stream()
                        .map(this::toTableConstraint)
                        .toList();

        return new SqlPreparationContext.Table(
                snapshot.name(),
                columns,
                constraints
        );
    }

    /*
     * =========================================================
     * Column
     * =========================================================
     */

    private SqlPreparationContext.Column toColumn(
            ColumnSnapshot snapshot
    ) {
        boolean nullable =
                snapshot.constraints()
                        .stream()
                        .noneMatch(
                                NotNullConstraintSnapshot.class::isInstance
                        );

        SqlPreparationContext.DefaultValue defaultValue =
                findDefaultValue(
                        snapshot
                );

        return new SqlPreparationContext.Column(
                snapshot.name(),
                toColumnType(
                        snapshot.type()
                ),
                nullable,
                defaultValue,
                GenerationStrategy.NONE
        );
    }

    /*
     * =========================================================
     * Column Type
     * =========================================================
     */

    private SqlPreparationContext.ColumnType toColumnType(
            ColumnTypeSnapshot snapshot
    ) {
        return new SqlPreparationContext.ColumnType(
                toTypeFamily(
                        snapshot.family()
                ),
                snapshot.length(),
                snapshot.precision(),
                snapshot.scale()
        );
    }

    private TypeFamily toTypeFamily(
            RelationalTypeFamily family
    ) {
        return switch (family) {
            case INTEGER ->
                    TypeFamily.INTEGER;

            case VARCHAR ->
                    TypeFamily.VARCHAR;

            case BIGINT ->
                    TypeFamily.BIGINT;

            case FLOAT ->
                    TypeFamily.FLOAT;

            case DOUBLE ->
                    TypeFamily.DOUBLE;

            case DATE ->
                    TypeFamily.DATE;

            case DATETIME,
                 TIMESTAMP ->
                    TypeFamily.TIMESTAMP;

            case BOOLEAN ->
                    TypeFamily.BOOLEAN;

            /*
             * 현재 SqlPreparationContext.TypeFamily이
             * TIME / TIMEZONE을 표현하지 못한다.
             *
             * 정보를 임의로 TIMESTAMP로 뭉개지 않고
             * 명시적으로 실패시킨다.
             */
            case TIME ->
                    throw new UnsupportedOperationException(
                            "The SQL preparation model does not "
                                    + "support the TIME type yet."
                    );

            case TIMEZONE ->
                    throw new UnsupportedOperationException(
                            "The SQL preparation model does not "
                                    + "support the TIMEZONE type yet."
                    );
        };
    }

    /*
     * =========================================================
     * DEFAULT
     * =========================================================
     */

    private SqlPreparationContext.DefaultValue findDefaultValue(
            ColumnSnapshot column
    ) {
        List<DefaultValueConstraintSnapshot> defaults =
                column.constraints()
                        .stream()
                        .filter(
                                DefaultValueConstraintSnapshot.class::isInstance
                        )
                        .map(
                                DefaultValueConstraintSnapshot.class::cast
                        )
                        .toList();

        if (defaults.isEmpty()) {
            return null;
        }

        if (defaults.size() > 1) {
            throw new IllegalStateException(
                    "A column can have only one DEFAULT: "
                            + column.name()
            );
        }

        return toDefaultValue(
                defaults.get(0)
        );
    }

    private SqlPreparationContext.DefaultValue toDefaultValue(
            DefaultValueConstraintSnapshot snapshot
    ) {
        return new SqlPreparationContext.DefaultValue(
                toDefaultValueType(
                        snapshot.type()
                ),
                snapshot.value()
        );
    }

    private DefaultValueType toDefaultValueType(
            DefaultValueTypeSnapshot type
    ) {
        return switch (type) {
            case STRING ->
                    DefaultValueType.STRING;

            case NUMBER ->
                    DefaultValueType.NUMBER;

            case BOOLEAN ->
                    DefaultValueType.BOOLEAN;

            case NULL ->
                    DefaultValueType.NULL;

            case CURRENT_DATE ->
                    DefaultValueType.CURRENT_DATE;

            case CURRENT_TIMESTAMP ->
                    DefaultValueType.CURRENT_TIMESTAMP;
        };
    }

    /*
     * =========================================================
     * Table Constraint
     * =========================================================
     */

    private TableConstraint toTableConstraint(
            TableConstraintSnapshot snapshot
    ) {
        TableConstraintPreparationMapper<
                ? extends TableConstraintSnapshot> mapper =
                tableConstraintMappers.get(
                        snapshot.getClass()
                );

        if (mapper == null) {
            throw new IllegalArgumentException(
                    "Unsupported TableConstraintSnapshot: "
                            + snapshot.getClass().getName()
            );
        }

        return mapTableConstraint(
                mapper,
                snapshot
        );
    }

    @SuppressWarnings("unchecked")
    private <S extends TableConstraintSnapshot>
    TableConstraint mapTableConstraint(
            TableConstraintPreparationMapper<S> mapper,
            TableConstraintSnapshot snapshot
    ) {
        return mapper.map(
                (S) snapshot
        );
    }
}
