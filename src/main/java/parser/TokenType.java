package parser;

public enum TokenType {
    ENTITY, RELATION,

    PK, UNIQUE, NOT, NULL, DEFAULT,

    INT, STRING, BOOLEAN, DATE, TIMESTAMP,

    TOTAL, PARTIAL,

    IDENTIFIER,
    NUMBER,
    STRING_LITERAL,
    LBRACKET, RBRACKET,
    ARROW, PLUS,
    EOF
}
