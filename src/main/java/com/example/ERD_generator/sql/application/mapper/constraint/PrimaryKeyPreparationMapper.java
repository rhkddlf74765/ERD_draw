package com.example.ERD_generator.sql.application.mapper.constraint;

import com.example.ERD_generator.relationalModel.snapshot.constraint.PrimaryKeyConstraintSnapshot;
import com.example.ERD_generator.sql.domain.preparation.constraint.PrimaryKeyConstraint;
import com.example.ERD_generator.sql.domain.preparation.constraint.TableConstraint;

public final class PrimaryKeyPreparationMapper
        implements TableConstraintPreparationMapper<
        PrimaryKeyConstraintSnapshot> {

    @Override
    public Class<PrimaryKeyConstraintSnapshot> sourceType() {
        return PrimaryKeyConstraintSnapshot.class;
    }

    @Override
    public TableConstraint map(
            PrimaryKeyConstraintSnapshot source
    ) {
        return new PrimaryKeyConstraint(
                source.columns()
        );
    }
}
