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
                    "Column 이름은 비어 있을 수 없습니다."
            );
        }

        Objects.requireNonNull(
                type,
                "Column type은 null일 수 없습니다."
        );

        Objects.requireNonNull(
                constraints,
                "Column constraints는 null일 수 없습니다."
        );

        constraints = List.copyOf(constraints);
    }
}
