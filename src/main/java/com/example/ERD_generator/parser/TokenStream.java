package com.example.ERD_generator.parser;

import lombok.Getter;

import java.util.List;

@Getter
public class TokenStream {

    private final List<Token> tokens;
    private int index = 0;

    public TokenStream(List<Token> tokens) {
        this.tokens = tokens;
    }

    public Token next() {
        return tokens.get(index++);
    }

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
