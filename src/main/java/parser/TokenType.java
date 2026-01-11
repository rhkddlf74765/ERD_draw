package parser;

public enum TokenType {
    // Entry Type
    ENTITY, RELATION,
    // Constraint
    PK, UNIQUE, NOT, NULL, DEFAULT,
    // Attr Type
    INT, Varchar, BOOLEAN, DATE, TIMESTAMP,
    // Cardinality
    One, Many,
    // Participation
    TOTAL, PARTIAL,

    IDENTIFIER,
    NUMBER,
    STRING_LITERAL,
    LBRACKET, RBRACKET,
    ARROW, PLUS,
    EOF
}
