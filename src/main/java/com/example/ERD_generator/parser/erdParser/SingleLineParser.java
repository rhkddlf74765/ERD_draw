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

    /**
     * DSL 한 줄을 파싱한다. 첫 단어가 Entity면 엔티티, Relation이면 관계, 그 밖에는 속성 줄로 읽는다.
     * 파싱 오류 메시지 앞에는 화면의 줄 번호를 {@code [N번째 줄]} 형식으로 붙인다(문법 오류 정리 1절).
     *
     * @param request 줄 내용과 줄 번호
     * @return 파싱한 줄
     * @throws ParseException 문법에 맞지 않는 경우. 메시지는 {@code [N번째 줄] ...} 형식이다
     */
    @Override
    public ParsedDTO parse(ParserRequest request) throws ParseException {
        try {
            return parseLine(request);
        } catch (ParseException e) {
            throw new ParseException("[" + request.lineNum() + "번째 줄] " + e.getMessage(), e.getErrorOffset());
        }
    }

    /**
     * 줄 번호를 붙이기 전의 실제 파싱을 한다. 오류 메시지에는 줄 번호를 넣지 않는다.
     *
     * @param request 줄 내용과 줄 번호
     * @return 파싱한 줄
     * @throws ParseException 문법에 맞지 않는 경우
     */
    private ParsedDTO parseLine(ParserRequest request) throws ParseException {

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

    /**
     * 엔티티 줄({@code Entity 이름})의 이름을 읽는다. 엔티티 선언은 이름 하나로 끝나야 한다.
     *
     * @param stream Entity 키워드 다음 위치의 토큰
     * @return 파싱한 엔티티
     * @throws ParseException 이름이 없거나(ENT-01) 이름 뒤에 단어가 더 있는 경우(ENT-02)
     */
    private ParsedEntityDTO parseEntity(TokenStream stream) throws ParseException {
        if (stream.peek().getType() == TokenType.EOF) {
            throw new ParseException("엔티티 이름이 없습니다", 0);
        }
        String name = consume(stream, TokenType.IDENTIFIER).getLexeme();

        Token extra = stream.peek();
        if (extra.getType() != TokenType.EOF) {
            throw new ParseException("'" + extra.getLexeme() + "': 엔티티 선언은 이름 하나로 끝나야 합니다", 0);
        }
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

            // COMPOSITE 선언은 이름 하나로 끝난다. 확인하지 않으면 뒤의 단어를 조용히 버렸다 (ATT-06)
            Token extra = stream.peek();
            if (extra.getType() != TokenType.EOF) {
                throw new ParseException("'" + extra.getLexeme() + "': 복합 속성 선언은 이름 하나로 끝나야 합니다", 0);
            }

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
            throw new ParseException("속성 '" + fullName + "'의 데이터 타입이 없습니다", 0);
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
            throw new ParseException("'" + t.getLexeme() + "': 속성 '" + fullName
                    + "'의 타입으로 읽었지만 지원하지 않는 데이터 타입입니다", 0);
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
                Token afterNot = stream.peek();
                if (afterNot.getType() == TokenType.EOF) {
                    throw new ParseException("NOT 다음에 NULL이 없습니다", 0);
                }
                // NOT NUL 같은 오타는 "NULL이 와야 한다"고 따로 안내하지 않고 지원하지 않는 제약조건으로 본다 (CON-01)
                if (afterNot.getType() != TokenType.NULL) {
                    throw unsupportedConstraint(afterNot);
                }
                consume(stream, TokenType.NULL);
                return new ParsedFlagConstraintDTO(ConstraintType.NOT_NULL);
            }
            case DEFAULT -> {
                consume(stream, TokenType.DEFAULT);

                Token valueToken = stream.next();
                if (valueToken.getType() == TokenType.EOF) {
                    throw new ParseException("DEFAULT 다음에 기본값이 없습니다", 0);
                }

                validateDefaultValue(attrType, valueToken);

                return new ParsedDefaultConstraintDTO(valueToken.getLexeme());
            }
            default -> throw unsupportedConstraint(stream.peek());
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

    /**
     * 관계 줄을 파싱한다: {@code Relation 이름 [참여] -- [참여] (-- [참여])*}.
     * 참여 엔티티가 2개면 이항, 3개 이상이면 N항 관계다.
     * {@code --}는 참여 엔티티를 나누는 구분 기호일 뿐이고, 키는 엔진이 카디널리티로 정한다.
     * {@code +}는 나중 확장을 위해 남겨 둔 예약 기호라 지금은 쓸 수 없다.
     *
     * @param stream {@code Relation} 키워드 다음 위치의 토큰
     * @return 이름과 입력 순서대로의 참여 엔티티
     * @throws ParseException 이름이나 참여 엔티티가 없거나, {@code +}를 썼거나, 참여 엔티티 뒤에 다른 단어가 있는 경우
     */
    private ParsedRelationshipDTO parseRelationship(TokenStream stream) throws ParseException {
        String name = consume(stream, TokenType.IDENTIFIER).getLexeme();

        List<ParsedParticipantDTO> participants = new ArrayList<>();
        participants.add(parseParticipant(stream));
        rejectReservedPlus(stream);

        consume(stream, TokenType.CONNECTION);
        participants.add(parseParticipant(stream));
        rejectReservedPlus(stream);

        while (match(stream, TokenType.CONNECTION)) {
            participants.add(parseParticipant(stream));
            rejectReservedPlus(stream);
        }

        Token extra = stream.peek();
        if (extra.getType() != TokenType.EOF) {
            throw new ParseException("'" + extra.getLexeme() + "': 관계 선언은 마지막 참여 엔티티의 ']'로 끝나야 합니다", 0);
        }

        return ParsedRelationshipDTO.builder()
                                    .name(name)
                                    .participantDTOS(participants)
                                    .build();
    }

    /**
     * 다음 토큰이 예약 기호 {@code +}이면 파싱 오류를 낸다.
     * 예전 문법은 {@code +}로 참여 엔티티를 이었지만, 지금은 {@code --}만 쓰고 {@code +}는 확장을 위해 남겨 둔다.
     *
     * @param stream 참여 엔티티 하나를 읽은 다음 위치의 토큰
     * @throws ParseException 다음 토큰이 {@code +}인 경우
     */
    private void rejectReservedPlus(TokenStream stream) throws ParseException {
        if (stream.peek().getType() == TokenType.PLUS) {
            throw new ParseException("'+': 참여 엔티티는 '--'로만 연결할 수 있습니다", 0);
        }
    }

    /**
     * 참여 엔티티 하나({@code [이름 카디널리티 참여방식]})를 읽는다.
     *
     * @param stream {@code [}가 와야 하는 위치의 토큰
     * @return 파싱한 참여 엔티티
     * @throws ParseException 카디널리티·참여 방식이 틀렸거나(REL-05, REL-07) 없는 경우(REL-06, REL-08), 그 밖의 형식 오류
     */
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
            default -> throw invalidCardinality(entityName, stream.peek());
        }

        switch (stream.peek().getType()){
            case TOTAL -> {consume(stream, TokenType.TOTAL); participation = Participation.TOTAL;}
            case PARTIAL -> {consume(stream, TokenType.PARTIAL); participation = Participation.PARTIAL;}
            default -> throw invalidParticipation(entityName, stream.peek());
        }
        consume(stream, TokenType.RBRACKET);

        return ParsedParticipantDTO.builder()
                .entityName(entityName)
                .cardi(cardinality)
                .participation(participation)
                .build();

    }

    /**
     * 제약조건 자리에 온 단어를 지원하지 않는 제약조건 오류로 만든다 (CON-01).
     *
     * @param token 제약조건 자리에 온 토큰
     * @return 던질 파싱 오류
     */
    private ParseException unsupportedConstraint(Token token) {
        return new ParseException("'" + token.getLexeme() + "': 지원하지 않는 제약조건입니다", 0);
    }

    /**
     * 카디널리티 자리의 토큰으로 오류를 만든다. 참여 방식, ']', 줄 끝이 오면 카디널리티를 빠뜨린 것으로 보고(REL-06),
     * 그 밖의 단어는 틀린 카디널리티로 본다(REL-05).
     *
     * @param entityName 참여 엔티티 이름
     * @param token 카디널리티 자리에 온 토큰
     * @return 던질 파싱 오류
     */
    private ParseException invalidCardinality(String entityName, Token token) {
        TokenType type = token.getType();
        boolean missing = type == TokenType.TOTAL || type == TokenType.PARTIAL
                || type == TokenType.RBRACKET || type == TokenType.EOF;
        if (missing) {
            return new ParseException("참여 엔티티 '" + entityName + "'의 카디널리티(ONE 또는 MANY)가 없습니다", 0);
        }
        return new ParseException("'" + token.getLexeme() + "': 카디널리티는 ONE 또는 MANY여야 합니다", 0);
    }

    /**
     * 참여 방식 자리의 토큰으로 오류를 만든다. ']'나 줄 끝이 오면 참여 방식을 빠뜨린 것으로 보고(REL-08),
     * 그 밖의 단어는 틀린 참여 방식으로 본다(REL-07).
     *
     * @param entityName 참여 엔티티 이름
     * @param token 참여 방식 자리에 온 토큰
     * @return 던질 파싱 오류
     */
    private ParseException invalidParticipation(String entityName, Token token) {
        TokenType type = token.getType();
        if (type == TokenType.RBRACKET || type == TokenType.EOF) {
            return new ParseException("참여 엔티티 '" + entityName + "'의 참여 방식(TOTAL 또는 PARTIAL)이 없습니다", 0);
        }
        return new ParseException("'" + token.getLexeme() + "': 참여 방식은 TOTAL 또는 PARTIAL이어야 합니다", 0);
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
