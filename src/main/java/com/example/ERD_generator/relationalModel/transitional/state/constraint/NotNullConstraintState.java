package com.example.ERD_generator.relationalModel.transitional.state.constraint;

import com.example.ERD_generator.relationalModel.snapshot.constraint.ColumnConstraintSnapshot;
import com.example.ERD_generator.relationalModel.snapshot.constraint.NotNullConstraintSnapshot;

public record NotNullConstraintState()
        implements ColumnConstraintState {

    @Override
    public ColumnConstraintSnapshot toSnapshot() {
        return NotNullConstraintSnapshot.from(this);
    }
}
