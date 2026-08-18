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
                    "Table 이름은 비어 있을 수 없습니다."
            );
        }

        Objects.requireNonNull(
                columns,
                "columns는 null일 수 없습니다."
        );

        Objects.requireNonNull(
                constraints,
                "constraints는 null일 수 없습니다."
        );

        columns = List.copyOf(columns);
        constraints = List.copyOf(constraints);
    }
}
