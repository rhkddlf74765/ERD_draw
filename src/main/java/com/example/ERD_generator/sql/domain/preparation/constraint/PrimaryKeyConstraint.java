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
                    "Primary Key에는 최소 하나의 column이 필요합니다."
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
                        "Primary Key column이 Table에 존재하지 않습니다: "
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
                    "Primary Key column 이름은 비어 있을 수 없습니다."
            );
        }
    }
}
