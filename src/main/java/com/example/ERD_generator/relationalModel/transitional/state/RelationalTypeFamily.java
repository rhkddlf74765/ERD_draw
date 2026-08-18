package com.example.ERD_generator.relationalModel.transitional.state;

public enum RelationalTypeFamily {

    INTEGER(true),
    VARCHAR(false),
    BIGINT(true),
    FLOAT(true),
    DOUBLE(true),

    DATE(false),
    TIME(false),
    DATETIME(false),
    TIMEZONE(false),
    TIMESTAMP(false),

    BOOLEAN(false);

    private final boolean numeric;

    RelationalTypeFamily(boolean numeric) {
        this.numeric = numeric;
    }

    public boolean isNumeric() {
        return numeric;
    }
}
