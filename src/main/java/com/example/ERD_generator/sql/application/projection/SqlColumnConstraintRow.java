package com.example.ERD_generator.sql.application.projection;

import com.example.ERD_generator.common.type.ConstraintType;

public record SqlColumnConstraintRow(
        Long columnId,
        ConstraintType constraintType,
        String value
) {

    public SqlColumnConstraintRow(
            Long columnId,
            ConstraintType constraintType
    ) {
        this(
                columnId,
                constraintType,
                null
        );
    }
}
