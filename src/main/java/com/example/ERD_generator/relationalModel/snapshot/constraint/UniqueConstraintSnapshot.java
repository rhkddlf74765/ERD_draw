package com.example.ERD_generator.relationalModel.snapshot.constraint;

import com.example.ERD_generator.relationalModel.transitional.state.constraint.UniqueConstraintState;

import java.util.List;

public record UniqueConstraintSnapshot(
        List<String> columns
) implements TableConstraintSnapshot {

    public UniqueConstraintSnapshot {
        columns = List.copyOf(columns);
    }

    public static UniqueConstraintSnapshot from(
            UniqueConstraintState state
    ) {
        return new UniqueConstraintSnapshot(
                state.columns()
        );
    }
}
