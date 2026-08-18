package com.example.ERD_generator.relationalModel.snapshot.constraint;

import com.example.ERD_generator.relationalModel.transitional.state.constraint.ForeignKeyConstraintState;

import java.util.List;

public record ForeignKeyConstraintSnapshot(
        List<String> localColumns,
        String referencedTable,
        List<String> referencedColumns
) implements TableConstraintSnapshot {

    public ForeignKeyConstraintSnapshot {
        localColumns =
                List.copyOf(localColumns);

        referencedColumns =
                List.copyOf(referencedColumns);
    }

    public static ForeignKeyConstraintSnapshot from(
            ForeignKeyConstraintState state
    ) {
        return new ForeignKeyConstraintSnapshot(
                state.localColumns(),
                state.referencedTable(),
                state.referencedColumns()
        );
    }
}
