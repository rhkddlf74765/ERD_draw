package com.example.ERD_generator.relationalModel.snapshot;

import com.example.ERD_generator.relationalModel.snapshot.constraint.ColumnConstraintSnapshot;
import com.example.ERD_generator.relationalModel.transitional.state.RelationalColumnState;
import com.example.ERD_generator.relationalModel.transitional.state.constraint.ColumnConstraintState;

import java.util.List;

public record ColumnSnapshot(
        String name,
        ColumnTypeSnapshot type,
        List<ColumnConstraintSnapshot> constraints
) {

    public ColumnSnapshot {
        constraints = List.copyOf(
                constraints
        );
    }

    public static ColumnSnapshot from(
            RelationalColumnState state
    ) {
        return new ColumnSnapshot(
                state.name(),
                ColumnTypeSnapshot.from(
                        state.type()
                ),
                state.constraints()
                        .stream()
                        .map(
                                ColumnConstraintState::toSnapshot
                        )
                        .toList()
        );
    }
}
