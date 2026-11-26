package com.example.ERD_generator.parser.erdParser;

import com.example.ERD_generator.ERDEngine.Domain.attribute.AttributeKind;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.*;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.parsedConstraintDTO.ParsedConstraintDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.parsedConstraintDTO.ParsedDefaultConstraintDTO;
import com.example.ERD_generator.application.dto.requestDTO.ParsedDTO.parsedConstraintDTO.ParsedFlagConstraintDTO;
import com.example.ERD_generator.application.dto.requestDTO.classifier.EntryType;
import com.example.ERD_generator.common.type.AttributeType;
import com.example.ERD_generator.common.type.Cardinality;
import com.example.ERD_generator.common.type.ConstraintType;
import com.example.ERD_generator.common.type.Participation;
import com.example.ERD_generator.parser.*;
import org.springframework.stereotype.Component;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;

@Component
public class SingleLineParser implements Parser {

    
    private final Lexer lexer;

    public SingleLineParser(Lexer lexer) {
        this.lexer = lexer;
    }

    @Override
    public ParsedDTO parse(ParserRequest request) throws ParseException {

        String input = request.input();
        int lineNum = request.lineNum();

        TokenStream stream = lexer.tokenize(input);

        Token first = stream.peek();

        ParsedDTO result;

        if (first.getType() == TokenType.ENTITY) {
            stream.next();
            result = parseEntity(stream);
            result.setEntryType(EntryType.ENTITY);
        }
        else if (first.getType() == TokenType.RELATION) {
            stream.next();
            result = parseRelationship(stream);
            result.setEntryType(EntryType.RELATIONSHIP);
        }
        else {
            result = parseAttribute(stream);
            result.setEntryType(EntryType.ATTRIBUTE);
        }

        result.setLineNumber(lineNum);

        return result;
    }

    private ParsedEntityDTO parseEntity(TokenStream stream) throws ParseException {
        String name = consume(stream, TokenType.IDENTIFIER).getLexeme();

        consume(stream, TokenType.EOF);
        return ParsedEntityDTO.builder()
                .name(name)
                .build();
    }

    /**
     * 속성 줄을 파싱한다: 이름(복합 속성이면 {@code 부모.자식}), 데이터 타입, 다중값 표시({@code []}), 제약조건 순서다.
     * {@code COMPOSITE 이름}은 복합 속성 선언으로 이름만 읽는다.
     *
     * @param stream 줄의 토큰. 첫 토큰이 Entity·Relation 키워드가 아닌 줄
     * @return 파싱한 속성
     * @throws ParseException 이름이 없거나, 데이터 타입이 없거나 지원하지 않는 타입이거나, 제약조건이 잘못된 경우
     */
    private ParsedAttributeDTO parseAttribute(TokenStream stream) throws ParseException {

        // use builder pattern
        ParsedAttributeDTO.ParsedAttributeDTOBuilder<?, ?> result = ParsedAttributeDTO.builder();

        // Composite Attribute 선언
        if (match(stream, TokenType.COMPOSITE)) {
            String name = consume(stream, TokenType.IDENTIFIER).getLexeme();

            result.attributeKind(AttributeKind.COMPOSITE);
            result.name(name);
            return result.build();
        }

        // Set Name
        String attrName = consume(stream, TokenType.IDENTIFIER).getLexeme();
        result.name(attrName);

        // set Kind
        AttributeKind kind = AttributeKind.SINGLEVALUED;

        /*
            composite attribute
            부모 이름 및 자식 이름을 DTO에 저장한 후 kind를 설정
         */
        String fullName = attrName;
        if (match(stream, TokenType.DOT)) {
            String childName = consume(stream, TokenType.IDENTIFIER).getLexeme();
            result.childName(childName);
            fullName = attrName + "." + childName;
        }

        Token t = stream.next();
        if (t.getType() == TokenType.EOF) {
            throw new ParseException("데이터 타입이 없습니다: " + fullName, 0);
        }

        if (match(stream, TokenType.ARRAY_BRACKET)) {
            kind = AttributeKind.MULTIVALUED;
        }

        result.attributeKind(kind);

        // Set Type
        AttributeType type;
        try {
            type = AttributeType.valueOf(t.getLexeme().toUpperCase());
            result.attributeType(type);
        } catch (IllegalArgumentException e) {
            throw new ParseException("잘못된 데이터 타입 : "+t.getLexeme(), 0);
        }

        // set constraints
        List<ParsedConstraintDTO> constraints = new ArrayList<>();
        while (stream.peek().getType() != TokenType.EOF){
            constraints.add(parseConstraint(stream, type));
        }

        result.constraints(constraints);

        // end
        consume(stream, TokenType.EOF);

        return result.build();
    }

    /**
     * 제약조건 하나를 파싱한다: {@code PK}, {@code UNIQUE}, {@code NOT NULL}, {@code DEFAULT 값}.
     *
     * @param stream 제약조건이 시작되는 위치의 토큰
     * @param attrType 속성의 데이터 타입. DEFAULT 값이 이 타입에 맞는지 검증한다
     * @return 파싱한 제약조건
     * @throws ParseException 지원하지 않는 제약조건이거나, NOT 뒤에 NULL이 없거나, DEFAULT 값이 없거나 타입에 맞지 않는 경우
     */
    private ParsedConstraintDTO parseConstraint(TokenStream stream, AttributeType attrType) throws ParseException {
        TokenType type = stream.peek().getType();
        switch(type){
            case PK -> {consume(stream, TokenType.PK); return new ParsedFlagConstraintDTO(ConstraintType.PRIMARY_KEY);}
            case UNIQUE -> { consume(stream, TokenType.UNIQUE); return new ParsedFlagConstraintDTO(ConstraintType.UNIQUE_KEY); }
            case NOT -> {
                consume(stream, TokenType.NOT);
                consume(stream, TokenType.NULL);
                return new ParsedFlagConstraintDTO(ConstraintType.NOT_NULL);
            }
            case DEFAULT -> {
                consume(stream, TokenType.DEFAULT);

                Token valueToken = stream.next();
                if (valueToken.getType() == TokenType.EOF) {
                    throw new ParseException("DEFAULT의 기본값이 없습니다", 0);
                }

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

    /*
    ***************************************************************
    ***************************************************************
    ***************************************************************
        N_Ary 입력 문법 고려해야 함
        1. [A]+[B] → [C] : A와 B의 id가 묶이고 C의 id는 별도로 존재
        2. [A]+[B]+[C] : 모든 관계가 동등하게 참여
        3. [A]+[B] -> [C] + [D] : A와 B의 id가 묶이고 C와 D의 id가 묶여서 별도로 존재
        3. [A]+[B] -> [C] + [D] -> [E] + [F] + [G] .....
    ***************************************************************
    ***************************************************************
    ***************************************************************
     */
    private ParsedRelationshipDTO parseRelationship(TokenStream stream) throws ParseException {
        // Set Name
        String name = consume(stream, TokenType.IDENTIFIER).getLexeme();

        // Parsing LHS
        List<ParsedParticipantDTO> participants = new ArrayList<>();
        do {
            participants.add(parseParticipant(stream));
        }   // For N_Ary
        while (match(stream, TokenType.PLUS));

        consume(stream, TokenType.CONNECTION);

        // Parsing RHS
        participants.add(parseParticipant(stream));

        consume(stream, TokenType.EOF);

        return ParsedRelationshipDTO.builder()
                                    .name(name)
                                    .participantDTOS(participants)
                                    .build();
    }

    private ParsedParticipantDTO parseParticipant(TokenStream stream) throws ParseException {
        // [<entity name> <cardinality> <participation>]

        consume(stream, TokenType.LBRACKET);
        // Set Name
        String entityName = consume(stream, TokenType.IDENTIFIER).getLexeme();

        // Set entity
        Cardinality cardinality;
        Participation participation;

        switch(stream.peek().getType()){
            case ONE -> {consume(stream, TokenType.ONE); cardinality = Cardinality.ONE;}
            case MANY -> {consume(stream, TokenType.MANY); cardinality = Cardinality.MANY;}
            default -> throw new ParseException("알 수 없는 Cardinaltiy : "+stream.peek().getLexeme(), 0);
        }

        switch (stream.peek().getType()){
            case TOTAL -> {consume(stream, TokenType.TOTAL); participation = Participation.TOTAL;}
            case PARTIAL -> {consume(stream, TokenType.PARTIAL); participation = Participation.PARTIAL;}
            default -> throw new ParseException("알 수 없는 Participation : "+stream.peek().getLexeme(), 0);
        }
        consume(stream, TokenType.RBRACKET);

        return ParsedParticipantDTO.builder()
                .entityName(entityName)
                .cardi(cardinality)
                .participation(participation)
                .build();

    }

    private Token consume(TokenStream stream, TokenType type) throws ParseException {
        Token token = stream.next();
        if (token.getType() != type) {
            throw new ParseException("Invalid token type "+type, 0);
        }
        return token;
    }

    private boolean match(TokenStream stream, TokenType type) {
        if (stream.peek().getType() == type) {
            stream.next();
            return true;
        }
        return false;
    }
}
