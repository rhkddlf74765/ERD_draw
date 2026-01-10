package parser;

public interface Lexer {
    Token next();
    Token peek();
}
