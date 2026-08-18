package com.example.ERD_generator.relationalModel.transitional.state.constraint;

import com.example.ERD_generator.relationalModel.snapshot.constraint.TableConstraintSnapshot;

public interface TableConstraintState {

    TableConstraintSnapshot toSnapshot();
}
