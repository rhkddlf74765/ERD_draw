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

    COMPOSITE,
    DOT,
    IDENTIFIER,
    NUMBER,
    DECIMAL,
    STRING_LITERAL,
    TRUE, FALSE,
    LBRACKET, RBRACKET,
    ARRAY_BRACKET,
    CONNECTION, PLUS,
    EOF
}
