package com.example.ERD_generator.parser;

public enum TokenType {
    // Entry Type
    ENTITY, RELATION,
    // Constraint
    PK, UNIQUE, NOT, NULL, DEFAULT,
    // Attr Type
    INT, VARCHAR, BIGINT, FLOAT, DOUBLE, DATE, TIME, DATETIME, TIMEZONE, TIMESTAMP,BOOLEAN,
    // Cardinality
    ONE, MANY,
    // Participation
    TOTAL, PARTIAL,

    IDENTIFIER,
    NUMBER,
    STRING_LITERAL,
    LBRACKET, RBRACKET,
    ARROW, PLUS,
    EOF
}
