package com.example.ERD_generator.sql.domain.preparation.constraint;

import java.util.Set;

public record CheckConstraint(
        String expression
) implements TableConstraint {

    public CheckConstraint {
        if (expression == null
                || expression.isBlank()) {

            throw new IllegalArgumentException(
                    "CHECK expression must not be blank."
            );
        }
    }

    @Override
    public void validateAgainst(
            Set<String> tableColumnNames
    ) {
        /*
         * 현재 CHECK는 raw expression으로 유지한다.
         *
         * SQL parser를 만드는 것이 목적이 아니므로
         * expression 내부까지 분석하지 않는다.
         */
    }
}
