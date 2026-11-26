package com.example.ERD_generator.parser;

import com.example.ERD_generator.support.UnitTest;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@UnitTest
@DisplayName("토큰 스트림")
class TokenStreamTest {

    /**
     * 이름 하나와 EOF로 된 스트림을 만든다.
     *
     * @return 토큰 두 개짜리 스트림
     */
    private TokenStream singleWordStream() {
        return new TokenStream(List.of(new Token(TokenType.IDENTIFIER, "name"), new Token(TokenType.EOF, "")));
    }

    @Test
    @DisplayName("EOF를 읽은 뒤에 다시 읽어도 예외 없이 EOF를 돌려준다")
    void nextAfterEofReturnsEof() {
        // given
        TokenStream stream = singleWordStream();
        stream.next();
        stream.next();

        // when
        Token token = stream.next();

        // then
        assertEquals(TokenType.EOF, token.getType());
    }

    @Test
    @DisplayName("EOF를 읽은 뒤에 다음 토큰을 확인해도 예외 없이 EOF를 돌려준다")
    void peekAfterEofReturnsEof() {
        // given
        TokenStream stream = singleWordStream();
        stream.next();
        stream.next();

        // when
        Token token = stream.peek();

        // then
        assertEquals(TokenType.EOF, token.getType());
    }
}
