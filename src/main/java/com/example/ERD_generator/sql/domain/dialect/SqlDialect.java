package com.example.ERD_generator.sql.domain.dialect;

public enum SqlDialect {

    POSTGRESQL(
            new SqlDialectProperties(
                    63,
                    IdentifierLengthUnit.BYTE
            )
    ),

    MYSQL(
            new SqlDialectProperties(
                    64,
                    IdentifierLengthUnit.CHARACTER
            )
    ),

    MARIADB(
            new SqlDialectProperties(
                    64,
                    IdentifierLengthUnit.CHARACTER
            )
    );

    private final SqlDialectProperties properties;

    SqlDialect(SqlDialectProperties properties) {
        this.properties = properties;
    }

    public SqlDialectProperties properties() {
        return properties;
    }
}
