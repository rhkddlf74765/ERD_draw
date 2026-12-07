package com.example.ERD_generator.relationalModel.transitional.state;

import com.example.ERD_generator.relationalModel.transitional.state.constraint.TableConstraintState;

import java.util.List;
import java.util.Objects;

public record RelationalTableState(
        String name,
        List<RelationalColumnState> columns,
        List<TableConstraintState> constraints
) {

    public RelationalTableState {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Table name must not be blank."
            );
        }

        Objects.requireNonNull(
                columns,
                "columns must not be null."
        );

        Objects.requireNonNull(
                constraints,
                "constraints must not be null."
        );

        columns = List.copyOf(columns);
        constraints = List.copyOf(constraints);
    }
}
