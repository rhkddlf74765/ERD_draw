package com.example.ERD_generator.relationalModel.transitional.state;

import com.example.ERD_generator.relationalModel.transitional.state.constraint.ColumnConstraintState;

import java.util.List;
import java.util.Objects;

public record RelationalColumnState(
        String name,
        RelationalColumnTypeState type,
        List<ColumnConstraintState> constraints
) {

    public RelationalColumnState {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Column name must not be blank."
            );
        }

        Objects.requireNonNull(
                type,
                "Column type must not be null."
        );

        Objects.requireNonNull(
                constraints,
                "Column constraints must not be null."
        );

        constraints = List.copyOf(constraints);
    }
}
