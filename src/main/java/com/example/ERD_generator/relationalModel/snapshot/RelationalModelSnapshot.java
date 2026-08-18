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
                "tables는 null일 수 없습니다."
        );

        tables =
                List.copyOf(tables);
    }

    public static RelationalModelSnapshot from(
            List<RelationalTableState> states
    ) {
        Objects.requireNonNull(
                states,
                "states는 null일 수 없습니다."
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
