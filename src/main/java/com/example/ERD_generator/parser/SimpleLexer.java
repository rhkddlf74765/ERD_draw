package com.example.ERD_generator.parser;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SimpleLexer implements Lexer {

    private List<Token> tokens;
    private int index = 0;

    private static final Map<String, TokenType> KEYWORDS = Map.ofEntries(
            // Entry Type
            Map.entry("Entity", TokenType.ENTITY),
            Map.entry("Relation", TokenType.RELATION),
            // Constraint
            Map.entry("PK", TokenType.PK),
            Map.entry("UNIQUE", TokenType.UNIQUE),
            Map.entry("NOT", TokenType.NOT),
            Map.entry("NULL", TokenType.NULL),
            Map.entry("DEFAULT", TokenType.DEFAULT),
            // Attr Type
            // INT, VARCHAR, BIGINT, FLOAT, DOUBLE, DATE, TIME, DATETIME, TIMEZONE, TIMESTAMP, BOOLEAN
            Map.entry("INT", TokenType.INT),
            Map.entry("VARCHAR", TokenType.VARCHAR),
            Map.entry("BIGINT", TokenType.BIGINT),
            Map.entry("FLOAT", TokenType.FLOAT),
            Map.entry("DOUBLE", TokenType.DOUBLE),
            Map.entry("DATE", TokenType.DATE),
            Map.entry("TIME", TokenType.TIME),
            Map.entry("DATETIME", TokenType.DATETIME),
            Map.entry("TIMEZONE", TokenType.TIMEZONE),
            Map.entry("TIMESTAMP", TokenType.TIMESTAMP),
            Map.entry("BOOLEAN", TokenType.BOOLEAN),
            // Cardinality
            Map.entry("ONE", TokenType.ONE),
            Map.entry("MANY", TokenType.MANY),
            //Participation
            Map.entry("TOTAL", TokenType.TOTAL),
            Map.entry("PARTIAL", TokenType.PARTIAL),
            // boolean default value
            Map.entry("TRUE", TokenType.TRUE),
            Map.entry("FALSE", TokenType.FALSE)
    );

    public SimpleLexer()  {}

    @Override
    public List<Token> tokenize(String input) throws ParseException {
        List<Token> tokens = new ArrayList<>();
        int i = 0;
        int length = input.length();

        while (i < length) {
            char c = input.charAt(i);

            // 1️⃣ 공백 무시
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }

            // 2️⃣ ARROW ->
            if (c == '-' && i + 1 < length && input.charAt(i + 1) == '-') {
                tokens.add(new Token(TokenType.CONNECTION, "--"));
                i += 2;
                continue;
            }

            // 3️⃣ PLUS +
            if (c == '+') {
                tokens.add(new Token(TokenType.PLUS, "+"));
                i++;
                continue;
            }

            // 3.5️⃣ DOT . (추가된 부분)
            if (c == '.') {
                tokens.add(new Token(TokenType.DOT, ".")); // TokenType.DOT 추가 필요
                i++;
                continue;
            }

            // 4️⃣ BRACKETS
            if (c == '[') {
                if (i + 1 < length && input.charAt(i + 1) == ']') {
                    tokens.add(new Token(TokenType.ARRAY_BRACKET, "[]")); // TokenType에 ARRAY_BRACKETS 추가 필요
                    i += 2;
                } else {
                    tokens.add(new Token(TokenType.LBRACKET, "["));
                    i++;
                }
                continue;
            }
            if (c == ']') {
                tokens.add(new Token(TokenType.RBRACKET, "]"));
                i++;
                continue;
            }

            if (c =='\''){
                StringBuilder sb = new StringBuilder();
                i++;
                while (i < length && input.charAt(i) != '\'') {
                    sb.append(input.charAt(i));
                    i++;
                }
                if (i >= length) throw new ParseException("Unterminated quote for STRING LITERAL", i);
                i++;
                tokens.add(new Token(TokenType.STRING_LITERAL, sb.toString()));
                continue;
            }

            // 5️⃣ NUMBER
            if (Character.isDigit(c) || (c == '.' && i + 1 < length && Character.isDigit(input.charAt(i + 1)))) {
                StringBuilder sb = new StringBuilder();
                boolean hasDot = false;

                while (i < length && (Character.isDigit(input.charAt(i))|| input.charAt(i) == '.')) {
                    if (input.charAt(i) == '.'){
                        if (hasDot) break;
                        hasDot = true;
                    }
                    sb.append(input.charAt(i));
                    i++;
                }

                TokenType type = hasDot ? TokenType.DECIMAL : TokenType.NUMBER;

                tokens.add(new Token(type, sb.toString()));
                continue;
            }

            // 6️⃣ IDENTIFIER / KEYWORD
            if (Character.isLetter(c) || c == '_') {
                StringBuilder sb = new StringBuilder();

                while (i < length &&
                        (Character.isLetterOrDigit(input.charAt(i)) || input.charAt(i) == '_')) {
                    sb.append(input.charAt(i));
                    i++;
                }
                String word = sb.toString();

                TokenType type = KEYWORDS.getOrDefault(word, TokenType.IDENTIFIER);
                tokens.add(new Token(type, word));
                continue;
            }

            // 7️⃣ Unknown
            throw new ParseException("Unrecognize letter: "+ c,i);
        }

        tokens.add(new Token(TokenType.EOF, ""));
        this.tokens = tokens;
        return tokens;
    }

    @Override
    public Token next() {
        return tokens.get(index++);
    }

    @Override
    public Token peek() {
        return tokens.get(index);
    }

    @Override
    public String toString(){
        StringBuilder sb = new StringBuilder();
        for (Token token : tokens){
            sb.append(token.toString());
        }
        return sb.toString();
    }
}
