package com.example.ERD_generator.parser;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.text.ParseException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class SimpleLexerTest {

    private SimpleLexer lexer;

    @BeforeEach
    void setUp() {
        lexer = new SimpleLexer();
    }

    @Test
    @DisplayName("기본 키워드 및 식별자 토큰화 테스트")
    void tokenizeKeywordsTest() throws ParseException {
        String input = "Entity User INT PK";
        TokenStream tokenStream = lexer.tokenize(input);
        List<Token> tokens = tokenStream.getTokens();

        assertEquals(TokenType.ENTITY, tokens.get(0).getType());
        assertEquals(TokenType.IDENTIFIER, tokens.get(1).getType());
        assertEquals("User", tokens.get(1).getLexeme());
        assertEquals(TokenType.INT, tokens.get(2).getType());
        assertEquals(TokenType.PK, tokens.get(3).getType());
        assertEquals(TokenType.EOF, tokens.get(4).getType());
    }

    @Test
    @DisplayName("복합 기호(--, [], .) 토큰화 테스트")
    void tokenizeSymbolsTest() throws ParseException {
        String input = "User.name -- []";
        List<Token> tokens = lexer.tokenize(input).getTokens();

        assertEquals(TokenType.IDENTIFIER, tokens.get(0).getType());
        assertEquals(TokenType.DOT, tokens.get(1).getType());
        assertEquals(TokenType.IDENTIFIER, tokens.get(2).getType());
        assertEquals(TokenType.CONNECTION, tokens.get(3).getType()); // --
        assertEquals(TokenType.ARRAY_BRACKET, tokens.get(4).getType()); // []
    }

    @Test
    @DisplayName("숫자(정수/실수) 및 문자열 리터럴 테스트")
    void tokenizeLiteralsTest() throws ParseException {
        String input = "123 45.67 'Hello World'";
        List<Token> tokens = lexer.tokenize(input).getTokens();

        assertEquals(TokenType.NUMBER, tokens.get(0).getType());
        assertEquals("123", tokens.get(0).getLexeme());

        assertEquals(TokenType.DECIMAL, tokens.get(1).getType());
        assertEquals("45.67", tokens.get(1).getLexeme());

        assertEquals(TokenType.STRING_LITERAL, tokens.get(2).getType());
        assertEquals("Hello World", tokens.get(2).getLexeme());
    }

    @Test
    @DisplayName("Composite Attribute 테스트")
    void tokenizeCompositeAttributeTest() throws ParseException {
        String input = "User.name";
        List<Token> tokens = lexer.tokenize(input).getTokens();

        assertEquals(TokenType.IDENTIFIER, tokens.get(0).getType());
        assertEquals("User", tokens.get(0).getLexeme());
        assertEquals(TokenType.IDENTIFIER, tokens.get(2).getType());
        assertEquals("name", tokens.get(2).getLexeme());

        input = "COMPOSITE User";
        tokens = lexer.tokenize(input).getTokens();
        assertEquals(TokenType.COMPOSITE, tokens.get(0).getType());
        assertEquals(TokenType.IDENTIFIER, tokens.get(1).getType());
        assertEquals("User", tokens.get(1).getLexeme());
    }

    @Test
    @DisplayName("알 수 없는 문자 포함 시 예외 발생")
    void tokenizeExceptionTest() {
        String input = "Entity #User";
        assertThrows(ParseException.class, () -> lexer.tokenize(input));
    }
}
