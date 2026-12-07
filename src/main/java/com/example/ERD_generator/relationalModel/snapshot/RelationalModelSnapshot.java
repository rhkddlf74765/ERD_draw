package com.example.ERD_generator.relationalModel.snapshot;

import com.example.ERD_generator.relationalModel.transitional.state.RelationalTableState;

import java.util.List;
import java.util.Objects;

public record RelationalModelSnapshot(
        List<TableSnapshot> tables
) {

    public RelationalModelSnapshot {
        Objects.requireNonNull(
                tables,
                "tables must not be null."
        );

        tables =
                List.copyOf(tables);
    }

    public static RelationalModelSnapshot from(
            List<RelationalTableState> states
    ) {
        Objects.requireNonNull(
                states,
                "states must not be null."
        );

        return new RelationalModelSnapshot(
                states.stream()
                        .map(
                                TableSnapshot::from
                        )
                        .toList()
        );
    }
}
