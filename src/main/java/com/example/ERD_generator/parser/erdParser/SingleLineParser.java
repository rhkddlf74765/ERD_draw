package com.example.ERD_generator.parser.erdParser;


import com.example.ERD_generator.application.dto.ParsedDTO.*;
import com.example.ERD_generator.application.dto.ParsedDTO.parsedDTOBuilder.ParsedAttributeDTOBuilder;
import com.example.ERD_generator.application.dto.ParsedDTO.parsedDTOBuilder.ParsedDTOBuilder;
import com.example.ERD_generator.application.dto.ParsedDTO.parsedDTOBuilder.ParsedEntityDTOBuilder;
import com.example.ERD_generator.application.dto.ParsedDTO.parsedDTOBuilder.ParsedRelationshipDTOBUilder;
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

import java.text.ParseException;

public class SingleLineParser implements Parser {

    private final QueryRepository repository;
    private final Lexer lexer;

    public SingleLineParser(QueryRepository repository, Lexer lexer) {
        this.repository = repository;
        this.lexer = lexer;

    }

    @Override
    public ParsedDTO parse(String input, Action action, int lineNum) throws ParseException {
        Token first = lexer.peek();

        ParsedDTOBuilder<?> builder;

        if (first.getType() == TokenType.ENTITY) {
            lexer.next();
            builder = parseEntity();
        }
        else if (first.getType() == TokenType.RELATION) {
            lexer.next();
            builder = parseRelationship();
        }
        else {
            builder = parseAttribute();
        }

        ParsedDTO result = builder.action(action)
                                .lineNum(lineNum)
                                .build();

        repository.save(result);
        return result;
    }

    private ParsedEntityDTOBuilder parseEntity() throws ParseException {
        String name = consume(TokenType.IDENTIFIER).getLexeme();

        if (repository.existsEntity(name)){
            throw new ParseException("이미 존재하는 엔티티 이름: "+name, 0);
        }
        consume(TokenType.EOF);
        return new ParsedEntityDTOBuilder()
                .name(name);
    }

    private ParsedAttributeDTOBuilder parseAttribute() throws ParseException {
        ParsedAttributeDTOBuilder builder = new ParsedAttributeDTOBuilder();

        // get Entity
        ParsedDTO lastDTO = repository.getActiveParentEntity();
        if (lastDTO == null) throw new ParseException("속성이 들어갈 엔티티를 찾을 수 없음",0);

        int entityLineNum = lastDTO.getLineNum();
        builder.entityLineNum(entityLineNum);
        // Set Name
        String attrName = consume(TokenType.IDENTIFIER).getLexeme();
        builder.name(attrName);

        Token t = lexer.next();

        AttributeType type;
        // Set Type
        try {
            type = AttributeType.valueOf(t.getLexeme().toUpperCase());
            builder.type(type);
        } catch (IllegalArgumentException e) {
            throw new ParseException("잘못된 데이터 타입 : "+t.getLexeme(), 0);
        }

        while (lexer.peek().getType() != TokenType.EOF){
            builder.addConstraint(parseConstraint(type));
        }

        consume(TokenType.EOF);

        return builder;
    }

    private ParsedConstraintDTO parseConstraint(AttributeType attrType) throws ParseException {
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

                Token valueToken = lexer.next();

                validateDefaultValue(attrType, valueToken);

                return new ParsedDefaultConstraintDTO(valueToken.getLexeme());
            }
            default -> throw new ParseException("지원하지 않는 제약조건입니다: " + type, 0);
        }
    }

    private void validateDefaultValue(AttributeType attrType, Token token) throws ParseException {
        String value = token.getLexeme();
        TokenType tokenType = token.getType();

        switch(attrType){
            case INT, BIGINT -> {
                if (tokenType != TokenType.NUMBER) {
                    throw new ParseException("정수형 타입(" + attrType + ")에는 정수만 입력 가능합니다: " + value, 0);
                }
            }
            case FLOAT, DOUBLE -> {
                // 소수는 DECIMAL, 정수는 NUMBER 토큰이 올 수 있음
                if (tokenType != TokenType.DECIMAL && tokenType != TokenType.NUMBER) {
                    throw new ParseException("실수형 타입(" + attrType + ")에는 숫자만 입력 가능합니다: " + value, 0);
                }
            }
            case BOOLEAN -> {
                // true/false 키워드 혹은 문자열 확인
                if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
                    throw new ParseException("BOOLEAN 타입에는 true 또는 false만 입력 가능합니다: " + value, 0);
                }
            }
            case VARCHAR -> {
                // 문자열 리터럴 또는 일반 식별자 허용
                if (tokenType != TokenType.STRING_LITERAL && tokenType != TokenType.IDENTIFIER) {
                    throw new ParseException("VARCHAR 타입에는 문자열 값이 필요합니다: " + value, 0);
                }
            }
            case DATE, TIME, DATETIME, TIMESTAMP -> {
                // 날짜 관련 타입은 통상적으로 '2024-01-01' 형태의 문자열 리터럴로 받음
                if (tokenType != TokenType.STRING_LITERAL) {
                    throw new ParseException("날짜/시간 타입에는 'YYYY-MM-DD' 형식의 문자열이 필요합니다: " + value, 0);
                }
            }
        }
    }

    private ParsedRelationshipDTOBUilder parseRelationship() throws ParseException {
        // Set Name
        ParsedRelationshipDTOBUilder builder = new ParsedRelationshipDTOBUilder();

        String name = consume(TokenType.IDENTIFIER).getLexeme();
        builder.name(name);

        // Parsing LHS
        do {
            builder.addDominant(parseParticipant());
        }   // For N_Ary
        while (match(TokenType.PLUS));

        consume(TokenType.ARROW);

        // Parsing RHS
        builder.subordinate(parseParticipant());
        consume(TokenType.EOF);

        return builder;
    }

    private ParsedParticipantDTO parseParticipant() throws ParseException {
        // [<entity name> <cardinality> <participation>]

        consume(TokenType.LBRACKET);
        // Set Name
        String entityName = consume(TokenType.IDENTIFIER).getLexeme();

        // Set entity
        int entityLineNum = repository.getEntityLineNum(entityName);
        Cardinality cardinality;
        Participation participation;

        switch(lexer.peek().getType()){
            case TokenType.ONE -> {consume(TokenType.ONE); cardinality = Cardinality.ONE;}
            case TokenType.MANY -> {consume(TokenType.MANY); cardinality = Cardinality.MANY;}
            default -> throw new ParseException("알 수 없는 Cardinaltiy : "+lexer.peek().getLexeme(), 0);
        }

        switch (lexer.peek().getType()){
            case TokenType.TOTAL -> {consume(TokenType.TOTAL); participation = Participation.TOTAL;}
            case TokenType.PARTIAL -> {consume(TokenType.PARTIAL); participation = Participation.PARTIAL;}
            default -> throw new ParseException("알 수 없는 Participation : "+lexer.peek().getLexeme(), 0);
        }
        consume(TokenType.RBRACKET);

        return new ParsedParticipantDTO(entityLineNum, cardinality, participation);
    }

    private Token consume(TokenType type) throws ParseException {
        Token token = lexer.next();
        if (token.getType() != type) {
            throw new ParseException("Invalid token type "+type, 0);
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
