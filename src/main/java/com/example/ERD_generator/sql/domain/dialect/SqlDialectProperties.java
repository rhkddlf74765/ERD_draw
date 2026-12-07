package com.example.ERD_generator.sql.domain.dialect;

public record SqlDialectProperties(
        int maxIdentifierLength,
        IdentifierLengthUnit identifierLengthUnit
) {

    public SqlDialectProperties {
        if (maxIdentifierLength <= 0) {
            throw new IllegalArgumentException(
                    "maxIdentifierLength must be greater than 0."
            );
        }

        if (identifierLengthUnit == null) {
            throw new IllegalArgumentException(
                    "identifierLengthUnit must not be null."
            );
        }
    }
}
