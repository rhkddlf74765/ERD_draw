package com.example.ERD_generator.sql.domain.preparation.constraint;

import java.util.List;
import java.util.Objects;
import java.util.Set;

public record PrimaryKeyConstraint(
        List<String> columns
) implements TableConstraint {

    public PrimaryKeyConstraint {
        Objects.requireNonNull(columns);

        columns = List.copyOf(columns);

        if (columns.isEmpty()) {
            throw new IllegalArgumentException(
                    "A primary key needs at least one column."
            );
        }

        for (String column : columns) {
            requireColumnName(column);
        }
    }

    @Override
    public void validateAgainst(
            Set<String> tableColumnNames
    ) {
        for (String column : columns) {
            if (!tableColumnNames.contains(column)) {
                throw new IllegalArgumentException(
                        "Primary key column does not exist in the table: "
                                + column
                );
            }
        }
    }

    private static void requireColumnName(
            String column
    ) {
        Objects.requireNonNull(column);

        if (column.isBlank()) {
            throw new IllegalArgumentException(
                    "Primary key column name must not be blank."
            );
        }
    }
}
