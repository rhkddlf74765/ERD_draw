package com.example.ERD_generator.parser;

public interface Lexer {
    Token next();
    Token peek();
}
