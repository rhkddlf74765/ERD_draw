package com.example.ERD_generator.sql.application.mapper.constraint;

import com.example.ERD_generator.relationalModel.snapshot.constraint.TableConstraintSnapshot;
import com.example.ERD_generator.sql.domain.preparation.constraint.TableConstraint;

public interface TableConstraintPreparationMapper<
        S extends TableConstraintSnapshot
        > {

    Class<S> sourceType();

    TableConstraint map(S source);
}
