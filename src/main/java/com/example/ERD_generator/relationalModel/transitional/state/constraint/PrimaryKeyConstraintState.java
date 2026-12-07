package com.example.ERD_generator.relationalModel.transitional.state.constraint;

import com.example.ERD_generator.relationalModel.snapshot.constraint.PrimaryKeyConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.TableConstraintSnapshot;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public record PrimaryKeyConstraintState(
        List<String> columns
) implements TableConstraintState {

    public PrimaryKeyConstraintState {
        Objects.requireNonNull(
                columns,
                "Primary key columns must not be null."
        );

        if (columns.isEmpty()) {
            throw new IllegalArgumentException(
                    "A primary key needs at least one column."
            );
        }

        if (new HashSet<>(columns).size()
                != columns.size()) {

            throw new IllegalArgumentException(
                    "Primary key columns must not repeat."
            );
        }

        columns = List.copyOf(columns);
    }

    @Override
    public TableConstraintSnapshot toSnapshot() {
        return PrimaryKeyConstraintSnapshot.from(this);
    }
}
