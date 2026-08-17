package com.example.ERD_generator.sql.domain.preparation;

public enum DeferrableOption {
    UNSPECIFIED,

    NOT_DEFERRABLE,
    INITIALLY_IMMEDIATE,
    INITIALLY_DEFERRED
}
