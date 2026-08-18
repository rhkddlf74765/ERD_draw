package com.example.ERD_generator.sql.application.mapper.constraint;

import com.example.ERD_generator.relationalModel.snapshot.constraint.ForeignKeyConstraintSnapshot;
import com.example.ERD_generator.sql.domain.preparation.DeferrableOption;
import com.example.ERD_generator.sql.domain.preparation.ForeignKeyMatchType;
import com.example.ERD_generator.sql.domain.preparation.ReferentialAction;
import com.example.ERD_generator.sql.domain.preparation.constraint.ForeignKeyConstraint;
import com.example.ERD_generator.sql.domain.preparation.constraint.TableConstraint;

public final class ForeignKeyPreparationMapper
        implements TableConstraintPreparationMapper<
        ForeignKeyConstraintSnapshot> {

    @Override
    public Class<ForeignKeyConstraintSnapshot> sourceType() {
        return ForeignKeyConstraintSnapshot.class;
    }

    @Override
    public TableConstraint map(
            ForeignKeyConstraintSnapshot source
    ) {
        return new ForeignKeyConstraint(
                source.localColumns(),
                source.referencedTable(),
                source.referencedColumns(),

                ReferentialAction.UNSPECIFIED,
                ReferentialAction.UNSPECIFIED,
                ForeignKeyMatchType.UNSPECIFIED,
                DeferrableOption.UNSPECIFIED
        );
    }
}
