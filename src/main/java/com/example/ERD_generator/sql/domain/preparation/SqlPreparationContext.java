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
                        "A table needs at least one column."
                );
            }

            Set<String> columnNames =
                    new HashSet<>();

            for (Column column : columns) {
                if (!columnNames.add(column.name())) {
                    throw new IllegalArgumentException(
                            "Duplicate column name: "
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
                                "length must be greater than 0."
                        );
                    }

                    if (precision != null || scale != null) {
                        throw new IllegalArgumentException(
                                family
                                        + " does not take precision/scale."
                        );
                    }
                }

                case DECIMAL -> {
                    if (length != null) {
                        throw new IllegalArgumentException(
                                "DECIMAL does not take length."
                        );
                    }

                    if (precision != null && precision <= 0) {
                        throw new IllegalArgumentException(
                                "precision must be greater than 0."
                        );
                    }

                    if (scale != null && precision == null) {
                        throw new IllegalArgumentException(
                                "scale needs precision."
                        );
                    }

                    if (scale != null && scale < 0) {
                        throw new IllegalArgumentException(
                                "scale must not be negative."
                        );
                    }

                    if (precision != null
                            && scale != null
                            && scale > precision) {

                        throw new IllegalArgumentException(
                                "scale must not be greater than precision."
                        );
                    }
                }

                default -> {
                    if (length != null
                            || precision != null
                            || scale != null) {

                        throw new IllegalArgumentException(
                                family
                                        + " does not take length/precision/scale."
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
                                "Not a valid NUMBER default.",
                                e
                        );
                    }
                }

                case BOOLEAN -> {
                    Objects.requireNonNull(value);

                    if (!value.equalsIgnoreCase("true")
                            && !value.equalsIgnoreCase("false")) {

                        throw new IllegalArgumentException(
                                "BOOLEAN default must be true or false."
                        );
                    }
                }

                case NULL,
                     CURRENT_DATE,
                     CURRENT_TIMESTAMP -> {

                    if (value != null) {
                        throw new IllegalArgumentException(
                                type
                                        + " takes no separate value."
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
                            + " must not be blank."
            );
        }
    }
}