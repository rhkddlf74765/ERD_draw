package parser;

public class ParserContext {
    private final Lexer lexer;

    public ParserContext(Lexer lexer) {
        this.lexer = lexer;
    }

    public Token consume(TokenType expected) {
        Token token = lexer.next();
        if (token.getType() != expected) {
            throw new ParseException("Expected " + expected + " but got " + token.getType());
        }
        return token;
    }

    public boolean match(TokenType type) {
        if (lexer.peek().getType() == type) {
            lexer.next();
            return true;
        }
        return false;
    }

    public Token peek() {
        return lexer.peek();
    }
}
