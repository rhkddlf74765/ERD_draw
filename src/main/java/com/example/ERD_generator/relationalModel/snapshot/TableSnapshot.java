package com.example.ERD_generator.relationalModel.snapshot;

import com.example.ERD_generator.relationalModel.snapshot.constraint.TableConstraintSnapshot;
import com.example.ERD_generator.relationalModel.transitional.state.RelationalTableState;
import com.example.ERD_generator.relationalModel.transitional.state.constraint.TableConstraintState;

import java.util.List;

public record TableSnapshot(
        String name,
        List<ColumnSnapshot> columns,
        List<TableConstraintSnapshot> constraints
) {

    public TableSnapshot {
        columns =
                List.copyOf(columns);

        constraints =
                List.copyOf(constraints);
    }

    public static TableSnapshot from(
            RelationalTableState state
    ) {
        return new TableSnapshot(
                state.name(),
                state.columns()
                        .stream()
                        .map(
                                ColumnSnapshot::from
                        )
                        .toList(),
                state.constraints()
                        .stream()
                        .map(
                                TableConstraintState::toSnapshot
                        )
                        .toList()
        );
    }
}
