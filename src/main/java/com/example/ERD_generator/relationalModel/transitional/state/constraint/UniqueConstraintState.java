package com.example.ERD_generator.relationalModel.transitional.state.constraint;

import com.example.ERD_generator.relationalModel.snapshot.constraint.TableConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.UniqueConstraintSnapshot;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public record UniqueConstraintState(
        List<String> columns
) implements TableConstraintState {

    public UniqueConstraintState {
        Objects.requireNonNull(
                columns,
                "UNIQUE columns는 null일 수 없습니다."
        );

        if (columns.isEmpty()) {
            throw new IllegalArgumentException(
                    "UNIQUE는 최소 하나의 컬럼을 가져야 합니다."
            );
        }

        if (new HashSet<>(columns).size()
                != columns.size()) {

            throw new IllegalArgumentException(
                    "UNIQUE 컬럼은 중복될 수 없습니다."
            );
        }

        columns = List.copyOf(columns);
    }

    @Override
    public TableConstraintSnapshot toSnapshot() {
        return UniqueConstraintSnapshot.from(this);
    }
}
