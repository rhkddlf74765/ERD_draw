package parser.erdParser;


import application.dto.*;
import application.dto.classifier.Action;
import application.dto.classifier.EntryType;
import application.dto.constraintDTO.ConstraintDTO;
import application.dto.constraintDTO.DefaultConstraintDTO;
import application.dto.constraintDTO.FlagConstraintDTO;
import common.type.AttributeType;
import common.type.Cardinality;
import common.type.ConstraintType;
import common.type.Participation;
import parser.*;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;

public class SingleLineParser implements Parser {

    private final QueryRepository repository;
    private final Lexer lexer;
    private final Action action;
    private final int lineNum;

    public SingleLineParser(QueryRepository repository, Lexer lexer, Action action, int lineNum) {
        this.repository = repository;
        this.lexer = lexer;
        this.action = action;
        this.lineNum = lineNum;
    }

    @Override
    public CommandDTO parse() throws ParseException {
        Token first = lexer.peek();

        CommandDTO result = null;
        if (first.getType() == TokenType.ENTITY) {
            lexer.next();
            result = parseEntity();
        }
        else if (first.getType() == TokenType.RELATION) {
            lexer.next();
            result = parseRelationship();
        }
        else {
            result = parseAttribute();
        }
        repository.save(result);
        return result;
    }

    private EntityDTO parseEntity() throws ParseException {
        String name = consume(TokenType.IDENTIFIER).getLexeme();

        if (action == Action.ADD && repository.existsEntity(name)){
            throw new ParseException("이미 존재하는 엔티티 이름: "+name, 0);
        }
        consume(TokenType.EOF);
        return new EntityDTO.Builder()
                .action(action)
                .lineNum(lineNum)
                .name(name)
                .build();
    }

    private AttributeDTO parseAttribute() throws ParseException {
        AttributeDTO.Builder builder = new AttributeDTO.Builder()
                                            .action(action)
                                            .lineNum(lineNum);
        // get Entity
        CommandDTO lastDTO = repository.getActiveParentEntity();
        if (lastDTO == null) throw new ParseException("속성이 들어갈 엔티티를 찾을 수 없음",0);

        int entityLineNum = lastDTO.getLineNum();
        builder.entityLineNum(entityLineNum);
        // Set Name
        String attrName = consume(TokenType.IDENTIFIER).getLexeme();
        builder.name(attrName);

        Token t = lexer.next();

        // Set Type
        try {
            AttributeType type = AttributeType.valueOf(t.getLexeme().toUpperCase());
            builder.type(type);
        } catch (IllegalArgumentException e) {
            throw new ParseException("잘못된 데이터 타입 : "+t.getLexeme(), 0);
        }

        while (lexer.peek().getType() != TokenType.EOF){
            builder.addConstraint(parseConstraint());
        }

        consume(TokenType.EOF);

        return builder.build();
    }

    private ConstraintDTO parseConstraint() throws ParseException {
        TokenType type = lexer.peek().getType();
        switch(type){
            case PK -> {consume(TokenType.PK); return new FlagConstraintDTO(ConstraintType.PRIMARY_KEY);}
            case UNIQUE -> { consume(TokenType.UNIQUE); return new FlagConstraintDTO(ConstraintType.UNIQUE_KEY); }
            case NOT -> {
                consume(TokenType.NOT);
                consume(TokenType.NULL);
                return new FlagConstraintDTO(ConstraintType.NOT_NULL);
            }
            case DEFAULT -> {
                consume(TokenType.DEFAULT);
                String value = consume(TokenType.NUMBER).getLexeme();
                return new DefaultConstraintDTO(value);
            }
            default -> throw new ParseException("지원하지 않는 제약조건입니다: " + type, 0);
        }
    }

    private RelationshipDTO parseRelationship() throws ParseException {
        // Set Name
        RelationshipDTO.Builder builder = new RelationshipDTO.Builder()
                                                .action(action)
                                                .lineNum(lineNum);
        String name = consume(TokenType.IDENTIFIER).getLexeme();
        builder.name(name);

        // Parsing LHS

        builder.addDominator(parseParticipant());
        // For N_Ary
        while (match(TokenType.PLUS)){
            builder.addDominator(parseParticipant());
        }

        consume(TokenType.ARROW);

        // Parsing RHS
        builder.dominant(parseParticipant());
        consume(TokenType.EOF);

        return builder.build();
    }

    private ParticipantDTO parseParticipant() throws ParseException {
        // [<entity name> <cardinality> <participation>]
        ParticipantDTO.Builder builder = new ParticipantDTO.Builder()
                                            .action(action)
                                            .lineNum(lineNum);

        consume(TokenType.LBRACKET);
        // Set Name
        String entityName = consume(TokenType.IDENTIFIER).getLexeme();

        // Set entity
        int entityLineNum = repository.getEntityLineNum(entityName);

        builder.entityLineNum(entityLineNum);

        switch(lexer.peek().getType()){
            case TokenType.ONE -> {consume(TokenType.ONE); builder.cardi(Cardinality.ONE);}
            case TokenType.MANY -> {consume(TokenType.MANY); builder.cardi(Cardinality.MANY);}
            default -> throw new ParseException("알 수 없는 Cardinaltiy : "+lexer.peek().getLexeme(), 0);
        }

        switch (lexer.peek().getType()){
            case TokenType.TOTAL -> {consume(TokenType.TOTAL); builder.participation(Participation.TOTAL);}
            case TokenType.PARTIAL -> {consume(TokenType.PARTIAL); builder.participation(Participation.PARTIAL);}
            default -> throw new ParseException("알 수 없는 Participation : "+lexer.peek().getLexeme(), 0);
        }
        consume(TokenType.RBRACKET);

        return builder.build();
    }

    private Token consume(TokenType type) throws ParseException {
        Token token = lexer.next();
        if (token.getType() != type) {
            throw new ParseException("Invalid token type"+type, 0);
        }
        return token;
    }

    private boolean match(TokenType type) {
        if (lexer.peek().getType() == type) {
            lexer.next();
            return true;
        }
        return false;
    }
}
