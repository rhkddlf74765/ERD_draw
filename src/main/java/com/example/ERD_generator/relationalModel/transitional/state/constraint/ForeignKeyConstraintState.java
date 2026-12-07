package com.example.ERD_generator.relationalModel.transitional.state.constraint;

import com.example.ERD_generator.relationalModel.snapshot.constraint.ForeignKeyConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.TableConstraintSnapshot;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public record ForeignKeyConstraintState(
        List<String> localColumns,
        String referencedTable,
        List<String> referencedColumns
) implements TableConstraintState {

    public ForeignKeyConstraintState {
        Objects.requireNonNull(
                localColumns,
                "localColumns must not be null."
        );

        Objects.requireNonNull(
                referencedColumns,
                "referencedColumns must not be null."
        );

        if (referencedTable == null
                || referencedTable.isBlank()) {
            throw new IllegalArgumentException(
                    "referencedTable must not be blank."
            );
        }

        if (localColumns.isEmpty()) {
            throw new IllegalArgumentException(
                    "A foreign key needs at least one column."
            );
        }

        if (localColumns.size()
                != referencedColumns.size()) {
            throw new IllegalArgumentException(
                    "Local and referenced column counts must match."
            );
        }

        if (new HashSet<>(localColumns).size()
                != localColumns.size()) {
            throw new IllegalArgumentException(
                    "Foreign key local columns must not repeat."
            );
        }

        localColumns = List.copyOf(localColumns);
        referencedColumns = List.copyOf(referencedColumns);
    }

    @Override
    public TableConstraintSnapshot toSnapshot() {
        return ForeignKeyConstraintSnapshot.from(this);
    }
}
