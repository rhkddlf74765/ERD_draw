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

    /**
     * 현재 토큰을 돌려주고 다음 토큰으로 넘어간다.
     * 마지막 토큰(렉서가 항상 붙이는 EOF)에서는 넘어가지 않으므로, 줄이 일찍 끝나도 이후의 읽기는 EOF를 받는다.
     * 그래서 파서는 목록 범위를 벗어나는 예외 대신 EOF를 보고 파싱 오류를 낼 수 있다.
     *
     * @return 현재 토큰. 끝에 도달했으면 마지막 토큰(EOF)
     */
    public Token next() {
        Token token = tokens.get(index);
        if (index < tokens.size() - 1) {
            index++;
        }
        return token;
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
