package com.example.ERD_generator.relationalModel.transitional.state.constraint;

import com.example.ERD_generator.relationalModel.snapshot.constraint.ForeignKeyConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.TableConstraintSnapshot;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public record ForeignKeyConstraintState(
        List<String> localColumns,
        String referencedTable,
        List<String> referencedColumns
) implements TableConstraintState {

    public ForeignKeyConstraintState {
        Objects.requireNonNull(
                localColumns,
                "localColumns는 null일 수 없습니다."
        );

        Objects.requireNonNull(
                referencedColumns,
                "referencedColumns는 null일 수 없습니다."
        );

        if (referencedTable == null
                || referencedTable.isBlank()) {
            throw new IllegalArgumentException(
                    "referencedTable은 비어 있을 수 없습니다."
            );
        }

        if (localColumns.isEmpty()) {
            throw new IllegalArgumentException(
                    "Foreign Key는 최소 하나의 컬럼을 가져야 합니다."
            );
        }

        if (localColumns.size()
                != referencedColumns.size()) {
            throw new IllegalArgumentException(
                    "local/referenced 컬럼 개수는 같아야 합니다."
            );
        }

        if (new HashSet<>(localColumns).size()
                != localColumns.size()) {
            throw new IllegalArgumentException(
                    "Foreign Key local column은 중복될 수 없습니다."
            );
        }

        localColumns = List.copyOf(localColumns);
        referencedColumns = List.copyOf(referencedColumns);
    }

    @Override
    public TableConstraintSnapshot toSnapshot() {
        return ForeignKeyConstraintSnapshot.from(this);
    }
}
