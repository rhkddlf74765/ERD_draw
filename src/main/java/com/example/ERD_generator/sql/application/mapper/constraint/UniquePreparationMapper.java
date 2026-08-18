package com.example.ERD_generator.sql.application.mapper.constraint;

import com.example.ERD_generator.relationalModel.snapshot.constraint.UniqueConstraintSnapshot;
import com.example.ERD_generator.sql.domain.preparation.constraint.TableConstraint;
import com.example.ERD_generator.sql.domain.preparation.constraint.UniqueConstraint;

public final class UniquePreparationMapper
        implements TableConstraintPreparationMapper<
        UniqueConstraintSnapshot> {

    @Override
    public Class<UniqueConstraintSnapshot> sourceType() {
        return UniqueConstraintSnapshot.class;
    }

    @Override
    public TableConstraint map(
            UniqueConstraintSnapshot source
    ) {
        return new UniqueConstraint(
                source.columns()
        );
    }
}
