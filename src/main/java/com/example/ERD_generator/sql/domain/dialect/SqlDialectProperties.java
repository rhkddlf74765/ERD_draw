package com.example.ERD_generator.sql.domain.dialect;

public record SqlDialectProperties(
        int maxIdentifierLength,
        IdentifierLengthUnit identifierLengthUnit
) {

    public SqlDialectProperties {
        if (maxIdentifierLength <= 0) {
            throw new IllegalArgumentException(
                    "maxIdentifierLength는 0보다 커야 합니다."
            );
        }

        if (identifierLengthUnit == null) {
            throw new IllegalArgumentException(
                    "identifierLengthUnit은 null일 수 없습니다."
            );
        }
    }
}
