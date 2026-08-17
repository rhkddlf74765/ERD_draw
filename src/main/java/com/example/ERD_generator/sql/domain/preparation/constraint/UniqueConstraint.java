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
                    "UNIQUE에는 최소 하나의 column이 필요합니다."
            );
        }

        for (String column : columns) {
            Objects.requireNonNull(column);

            if (column.isBlank()) {
                throw new IllegalArgumentException(
                        "UNIQUE column 이름은 비어 있을 수 없습니다."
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
                        "UNIQUE column이 Table에 존재하지 않습니다: "
                                + column
                );
            }
        }
    }
}
