package parser;

import application.dto.CommandDTO;

import java.util.ArrayList;
import java.util.List;

public class ErdParser implements Parser {

    private final ParserContext ctx;

    public ErdParser(ParserContext ctx) {this.ctx = ctx;}

    @Override
    public void parse() {
        List<CommandDTO> result = new ArrayList<>();
        while (ctx.peek().getType() != TokenType.EOF){
            result.add(ParseStatement());
        }
        return result;
    }

    private CommandDTO parseStatement() {
        if (ctx.match(TokenType.ENTITY)) {
            return parseEntity();
        }

        if (ctx.peek().type() == TokenType.IDENTIFIER) {
            // attribute or relationship
            Token lookahead = ctx.peek();
            // 관계는 '[' 가 뒤따름
            if (lookahead != null && ctx.peek().type() == TokenType.IDENTIFIER) {
                return parseAttributeOrRelationship();
            }
        }

        throw new ParseException("Unknown statement");
    }

    private EntityDTO parseEntity(){
        String name = ctx.consume(TokenType.IDENTIFIER).getLexeme()
    }
}
