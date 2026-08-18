package com.example.ERD_generator.relationalModel.snapshot.constraint;

import com.example.ERD_generator.relationalModel.transitional.state.constraint.NotNullConstraintState;

public record NotNullConstraintSnapshot()
        implements ColumnConstraintSnapshot {

    public static NotNullConstraintSnapshot from(
            NotNullConstraintState state
    ) {
        return new NotNullConstraintSnapshot();
    }
}
