package com.example.ERD_generator.parser;

import java.text.ParseException;
import java.util.List;

public interface Lexer {
    TokenStream tokenize(String input) throws ParseException;
}
