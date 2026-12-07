package com.example.ERD_generator.sql.domain.preparation.constraint;

import java.util.List;
import java.util.Objects;
import java.util.Set;

public record UniqueConstraint(
        List<String> columns
) implements TableConstraint {

    public UniqueConstraint {
        Objects.requireNonNull(columns);

        columns = List.copyOf(columns);

        if (columns.isEmpty()) {
            throw new IllegalArgumentException(
                    "UNIQUE needs at least one column."
            );
        }

        for (String column : columns) {
            Objects.requireNonNull(column);

            if (column.isBlank()) {
                throw new IllegalArgumentException(
                        "UNIQUE column name must not be blank."
                );
            }
        }
    }

    @Override
    public void validateAgainst(
            Set<String> tableColumnNames
    ) {
        for (String column : columns) {
            if (!tableColumnNames.contains(column)) {
                throw new IllegalArgumentException(
                        "UNIQUE column does not exist in the table: "
                                + column
                );
            }
        }
    }
}
