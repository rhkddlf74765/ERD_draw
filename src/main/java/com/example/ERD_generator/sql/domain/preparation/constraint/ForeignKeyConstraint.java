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
                    "A foreign key needs at least one local column."
            );
        }

        if (referencedColumns.isEmpty()) {
            throw new IllegalArgumentException(
                    "A foreign key needs at least one referenced column."
            );
        }

        if (localColumns.size()
                != referencedColumns.size()) {

            throw new IllegalArgumentException(
                    "Foreign key local and referenced column counts must match."
            );
        }

        if (referencedTable.isBlank()) {
            throw new IllegalArgumentException(
                    "referencedTable must not be blank."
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
                        "Foreign key local column does not exist in the table: "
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
                    "Foreign key column name must not be blank."
            );
        }
    }
}
