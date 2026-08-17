package com.example.ERD_generator.sql.domain.preparation;

import com.example.ERD_generator.sql.domain.preparation.constraint.TableConstraint;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public record SqlPreparationContext(
        List<Table> tables
) {

    public SqlPreparationContext {
        Objects.requireNonNull(tables);
        tables = List.copyOf(tables);
    }

    public record Table(
            String name,
            List<Column> columns,
            List<TableConstraint> constraints
    ) {

        public Table {
            requireName(name, "tableName");

            Objects.requireNonNull(columns);
            Objects.requireNonNull(constraints);

            columns = List.copyOf(columns);
            constraints = List.copyOf(constraints);

            if (columns.isEmpty()) {
                throw new IllegalArgumentException(
                        "Table에는 최소 하나의 column이 필요합니다."
                );
            }

            Set<String> columnNames =
                    new HashSet<>();

            for (Column column : columns) {
                if (!columnNames.add(column.name())) {
                    throw new IllegalArgumentException(
                            "중복된 column 이름입니다: "
                                    + column.name()
                    );
                }
            }

            Set<String> immutableColumnNames =
                    Set.copyOf(columnNames);

            for (TableConstraint constraint : constraints) {
                Objects.requireNonNull(constraint);

                /*
                 * Constraint의 종류를 Table이 분기하지 않는다.
                 *
                 * 각각의 Constraint가 자기 자신을
                 * Table column 집합에 대해 검증한다.
                 */
                constraint.validateAgainst(
                        immutableColumnNames
                );
            }
        }
    }

    public record Column(
            String name,
            ColumnType type,
            boolean nullable,
            DefaultValue defaultValue,
            GenerationStrategy generationStrategy
    ) {

        public Column {
            requireName(name, "columnName");
            Objects.requireNonNull(type);
            Objects.requireNonNull(generationStrategy);
        }
    }

    public record ColumnType(
            TypeFamily family,
            Integer length,
            Integer precision,
            Integer scale
    ) {

        public ColumnType {
            Objects.requireNonNull(family);

            switch (family) {

                case VARCHAR, CHAR -> {
                    if (length != null && length <= 0) {
                        throw new IllegalArgumentException(
                                "length는 0보다 커야 합니다."
                        );
                    }

                    if (precision != null || scale != null) {
                        throw new IllegalArgumentException(
                                family
                                        + "에는 precision/scale을 사용할 수 없습니다."
                        );
                    }
                }

                case DECIMAL -> {
                    if (length != null) {
                        throw new IllegalArgumentException(
                                "DECIMAL에는 length를 사용할 수 없습니다."
                        );
                    }

                    if (precision != null && precision <= 0) {
                        throw new IllegalArgumentException(
                                "precision은 0보다 커야 합니다."
                        );
                    }

                    if (scale != null && precision == null) {
                        throw new IllegalArgumentException(
                                "scale을 지정하려면 precision이 필요합니다."
                        );
                    }

                    if (scale != null && scale < 0) {
                        throw new IllegalArgumentException(
                                "현재 지원 범위에서 scale은 음수일 수 없습니다."
                        );
                    }

                    if (precision != null
                            && scale != null
                            && scale > precision) {

                        throw new IllegalArgumentException(
                                "scale은 precision보다 클 수 없습니다."
                        );
                    }
                }

                default -> {
                    if (length != null
                            || precision != null
                            || scale != null) {

                        throw new IllegalArgumentException(
                                family
                                        + "에는 length/precision/scale을 지정할 수 없습니다."
                        );
                    }
                }
            }
        }
    }

    public record DefaultValue(
            DefaultValueType type,
            String value
    ) {

        public DefaultValue {
            Objects.requireNonNull(type);

            switch (type) {

                case STRING -> {
                    Objects.requireNonNull(value);
                }

                case NUMBER -> {
                    Objects.requireNonNull(value);

                    try {
                        new BigDecimal(value);
                    } catch (NumberFormatException e) {
                        throw new IllegalArgumentException(
                                "올바른 NUMBER default가 아닙니다.",
                                e
                        );
                    }
                }

                case BOOLEAN -> {
                    Objects.requireNonNull(value);

                    if (!value.equalsIgnoreCase("true")
                            && !value.equalsIgnoreCase("false")) {

                        throw new IllegalArgumentException(
                                "BOOLEAN default는 true 또는 false여야 합니다."
                        );
                    }
                }

                case NULL,
                     CURRENT_DATE,
                     CURRENT_TIMESTAMP -> {

                    if (value != null) {
                        throw new IllegalArgumentException(
                                type
                                        + "에는 별도의 value를 지정하지 않습니다."
                        );
                    }
                }
            }
        }
    }

    private static void requireName(
            String value,
            String fieldName
    ) {
        Objects.requireNonNull(value);

        if (value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName
                            + "은 비어 있을 수 없습니다."
            );
        }
    }
}