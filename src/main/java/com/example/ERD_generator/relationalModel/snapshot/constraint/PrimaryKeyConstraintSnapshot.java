package com.example.ERD_generator.relationalModel.snapshot.constraint;

import com.example.ERD_generator.relationalModel.transitional.state.constraint.PrimaryKeyConstraintState;

import java.util.List;

public record PrimaryKeyConstraintSnapshot(
        List<String> columns
) implements TableConstraintSnapshot {

    public PrimaryKeyConstraintSnapshot {
        columns = List.copyOf(columns);
    }

    public static PrimaryKeyConstraintSnapshot from(
            PrimaryKeyConstraintState state
    ) {
        return new PrimaryKeyConstraintSnapshot(
                state.columns()
        );
    }
}
