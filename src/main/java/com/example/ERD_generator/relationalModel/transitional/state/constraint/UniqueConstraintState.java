package com.example.ERD_generator.relationalModel.transitional.state.constraint;

import com.example.ERD_generator.relationalModel.snapshot.constraint.TableConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.UniqueConstraintSnapshot;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public record UniqueConstraintState(
        List<String> columns
) implements TableConstraintState {

    public UniqueConstraintState {
        Objects.requireNonNull(
                columns,
                "UNIQUE columns must not be null."
        );

        if (columns.isEmpty()) {
            throw new IllegalArgumentException(
                    "UNIQUE needs at least one column."
            );
        }

        if (new HashSet<>(columns).size()
                != columns.size()) {

            throw new IllegalArgumentException(
                    "UNIQUE columns must not repeat."
            );
        }

        columns = List.copyOf(columns);
    }

    @Override
    public TableConstraintSnapshot toSnapshot() {
        return UniqueConstraintSnapshot.from(this);
    }
}
