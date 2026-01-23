package com.example.ERD_generator.parser.erdParser;


import application.dto.ParsedDTO.*;
import com.example.ERD_generator.application.dto.ParsedDTO.*;
import com.example.ERD_generator.application.dto.classifier.Action;
import com.example.ERD_generator.application.dto.ParsedDTO.parsedConstraintDTO.ParsedConstraintDTO;
import com.example.ERD_generator.application.dto.ParsedDTO.parsedConstraintDTO.ParsedDefaultConstraintDTO;
import com.example.ERD_generator.application.dto.ParsedDTO.parsedConstraintDTO.ParsedFlagConstraintDTO;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.common.type.Participation;
import com.example.ERD_generator.parser.Lexer;
import com.example.ERD_generator.parser.Parser;
import com.example.ERD_generator.parser.Token;
import com.example.ERD_generator.parser.TokenType;
import parser.*;

import java.text.ParseException;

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
    public ParsedDTO parse() throws ParseException {
        Token first = lexer.peek();

        ParsedDTO result = null;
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

    private ParsedEntityDTO parseEntity() throws ParseException {
        String name = consume(TokenType.IDENTIFIER).getLexeme();

        if (action == Action.ADD && repository.existsEntity(name)){
            throw new ParseException("이미 존재하는 엔티티 이름: "+name, 0);
        }
        consume(TokenType.EOF);
        return new ParsedEntityDTO.Builder()
                .action(action)
                .lineNum(lineNum)
                .name(name)
                .build();
    }

    private ParsedAttributeDTO parseAttribute() throws ParseException {
        ParsedAttributeDTO.Builder builder = new ParsedAttributeDTO.Builder()
                                            .action(action)
                                            .lineNum(lineNum);
        // get Entity
        ParsedDTO lastDTO = repository.getActiveParentEntity();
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

    private ParsedConstraintDTO parseConstraint() throws ParseException {
        TokenType type = lexer.peek().getType();
        switch(type){
            case PK -> {consume(TokenType.PK); return new ParsedFlagConstraintDTO(ConstraintType.PRIMARY_KEY);}
            case UNIQUE -> { consume(TokenType.UNIQUE); return new ParsedFlagConstraintDTO(ConstraintType.UNIQUE_KEY); }
            case NOT -> {
                consume(TokenType.NOT);
                consume(TokenType.NULL);
                return new ParsedFlagConstraintDTO(ConstraintType.NOT_NULL);
            }
            case DEFAULT -> {
                consume(TokenType.DEFAULT);
                String value = consume(TokenType.NUMBER).getLexeme();
                return new ParsedDefaultConstraintDTO(value);
            }
            default -> throw new ParseException("지원하지 않는 제약조건입니다: " + type, 0);
        }
    }

    private ParsedRelationshipDTO parseRelationship() throws ParseException {
        // Set Name
        ParsedRelationshipDTO.Builder builder = new ParsedRelationshipDTO.Builder()
                                                .action(action)
                                                .lineNum(lineNum);
        String name = consume(TokenType.IDENTIFIER).getLexeme();
        builder.name(name);

        // Parsing LHS

        builder.addDominant(parseParticipant());
        // For N_Ary
        while (match(TokenType.PLUS)){
            builder.addDominant(parseParticipant());
        }

        consume(TokenType.ARROW);

        // Parsing RHS
        builder.subordinate(parseParticipant());
        consume(TokenType.EOF);

        return builder.build();
    }

    private ParsedParticipantDTO parseParticipant() throws ParseException {
        // [<entity name> <cardinality> <participation>]
        ParsedParticipantDTO.Builder builder = new ParsedParticipantDTO.Builder()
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
