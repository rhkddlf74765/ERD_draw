package com.example.ERD_generator.relationalModel.transitional.state.constraint;

import com.example.ERD_generator.relationalModel.snapshot.constraint.ColumnConstraintSnapshot;

public interface ColumnConstraintState {

    ColumnConstraintSnapshot toSnapshot();
}
