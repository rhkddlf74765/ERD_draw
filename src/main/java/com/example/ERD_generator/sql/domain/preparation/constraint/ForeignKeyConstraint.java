package com.example.ERD_generator.sql.domain.preparation.constraint;

import com.example.ERD_generator.sql.domain.preparation.DeferrableOption;
import com.example.ERD_generator.sql.domain.preparation.ForeignKeyMatchType;
import com.example.ERD_generator.sql.domain.preparation.ReferentialAction;

import java.util.List;
import java.util.Objects;
import java.util.Set;

public record ForeignKeyConstraint(
        List<String> localColumns,
        String referencedTable,
        List<String> referencedColumns,

        ReferentialAction onDelete,
        ReferentialAction onUpdate,

        ForeignKeyMatchType matchType,

        DeferrableOption deferrable
) implements TableConstraint {

    public ForeignKeyConstraint {
        Objects.requireNonNull(localColumns);
        Objects.requireNonNull(referencedTable);
        Objects.requireNonNull(referencedColumns);
        Objects.requireNonNull(onDelete);
        Objects.requireNonNull(onUpdate);
        Objects.requireNonNull(matchType);
        Objects.requireNonNull(deferrable);

        localColumns =
                List.copyOf(localColumns);

        referencedColumns =
                List.copyOf(referencedColumns);

        if (localColumns.isEmpty()) {
            throw new IllegalArgumentException(
                    "Foreign Key에는 최소 하나의 local column이 필요합니다."
            );
        }

        if (referencedColumns.isEmpty()) {
            throw new IllegalArgumentException(
                    "Foreign Key에는 최소 하나의 referenced column이 필요합니다."
            );
        }

        if (localColumns.size()
                != referencedColumns.size()) {

            throw new IllegalArgumentException(
                    "Foreign Key의 local column과 referenced column 개수는 같아야 합니다."
            );
        }

        if (referencedTable.isBlank()) {
            throw new IllegalArgumentException(
                    "referencedTable은 비어 있을 수 없습니다."
            );
        }

        for (String column : localColumns) {
            requireColumnName(column);
        }

        for (String column : referencedColumns) {
            requireColumnName(column);
        }
    }

    @Override
    public void validateAgainst(
            Set<String> tableColumnNames
    ) {
        for (String localColumn : localColumns) {
            if (!tableColumnNames.contains(localColumn)) {
                throw new IllegalArgumentException(
                        "Foreign Key local column이 Table에 존재하지 않습니다: "
                                + localColumn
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
                    "Foreign Key column 이름은 비어 있을 수 없습니다."
            );
        }
    }
}
