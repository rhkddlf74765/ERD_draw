package com.example.ERD_generator.sql.domain.preparation;

public enum ReferentialAction {
    UNSPECIFIED,

    NO_ACTION,
    RESTRICT,
    CASCADE,
    SET_NULL,
    SET_DEFAULT
}
