package com.example.ERD_generator.relationalModel.transitional.state.constraint;

import com.example.ERD_generator.relationalModel.snapshot.constraint.PrimaryKeyConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.TableConstraintSnapshot;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public record PrimaryKeyConstraintState(
        List<String> columns
) implements TableConstraintState {

    public PrimaryKeyConstraintState {
        Objects.requireNonNull(
                columns,
                "Primary Key columns는 null일 수 없습니다."
        );

        if (columns.isEmpty()) {
            throw new IllegalArgumentException(
                    "Primary Key는 최소 하나의 컬럼을 가져야 합니다."
            );
        }

        if (new HashSet<>(columns).size()
                != columns.size()) {

            throw new IllegalArgumentException(
                    "Primary Key 컬럼은 중복될 수 없습니다."
            );
        }

        columns = List.copyOf(columns);
    }

    @Override
    public TableConstraintSnapshot toSnapshot() {
        return PrimaryKeyConstraintSnapshot.from(this);
    }
}
